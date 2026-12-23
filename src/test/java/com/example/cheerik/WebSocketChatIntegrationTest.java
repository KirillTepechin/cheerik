package com.example.cheerik;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.converter.SimpleMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.scheduling.concurrent.ConcurrentTaskScheduler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.Transport;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

import java.lang.reflect.Type;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebSocketChatIntegrationTest {
    @Value("${local.server.port}")
    private int port;

    private static final Pattern CSRF_META = Pattern.compile("name=\"_csrf\" content=\"([^\"]+)\"");
    private static final Pattern CHAT_TOPIC = Pattern.compile("data-topic=\"([^\"]+)\"");

    @Test
    void authenticatedUserCanSendMessageAndSpoofedFromIsIgnored() throws Exception {
        String suffix = String.valueOf(System.nanoTime());
        String alice = "ws_alice_" + suffix;
        String bob = "ws_bob_" + suffix;
        String base = "http://localhost:" + port;

        UserSession aliceSession = signupAndLogin(base, alice, "secret1");
        UserSession bobSession = signupAndLogin(base, bob, "secret1");
        HttpClient http = aliceSession.http();

        HttpResponse<String> chatPage = http.send(
                HttpRequest.newBuilder(URI.create(base + "/chat/" + bob)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, chatPage.statusCode());
        Matcher topicMatcher = CHAT_TOPIC.matcher(chatPage.body());
        assertTrue(topicMatcher.find());
        String topic = topicMatcher.group(1);

        WebSocketStompClient stompClient = createStompClient();
        StompSession session = connectStomp(stompClient, base, aliceSession);
        StompSession bobStompSession = connectStomp(stompClient, base, bobSession);

        BlockingQueue<String> received = new LinkedBlockingQueue<>();
        BlockingQueue<String> bobNotifications = new LinkedBlockingQueue<>();
        BlockingQueue<String> aliceNotifications = new LinkedBlockingQueue<>();

        session.subscribe("/topic/" + topic, stringFrameHandler(received));
        session.subscribe("/user/queue/notifications", stringFrameHandler(aliceNotifications));
        bobStompSession.subscribe("/user/queue/notifications", stringFrameHandler(bobNotifications));
        Thread.sleep(400);

        String messageText = "stomp hello " + suffix;
        StompHeaders sendHeaders = new StompHeaders();
        sendHeaders.setDestination("/app/chat");
        sendHeaders.add("content-type", "application/json");
        String json = "{\"to\":\"" + bob + "\",\"text\":\"" + messageText
                + "\",\"from\":\"" + bob + "\"}";
        session.send(sendHeaders, json.getBytes(StandardCharsets.UTF_8));

        String payload = received.poll(5, TimeUnit.SECONDS);
        assertNotNull(payload, "Сообщение не пришло в /topic/" + topic);
        assertTrue(payload.contains(messageText), payload);
        assertTrue(payload.contains("\"from\":\"" + alice + "\""), "Подмена отправителя должна игнорироваться: " + payload);
        assertTrue(payload.contains("\"to\":\"" + bob + "\""), payload);

        String notification = bobNotifications.poll(5, TimeUnit.SECONDS);
        assertNotNull(notification, "Уведомление получателю не пришло в /user/queue/notifications");
        assertTrue(notification.contains(messageText), notification);
        assertTrue(notification.contains("\"from\":\"" + alice + "\""), notification);
        assertEquals(null, aliceNotifications.poll(300, TimeUnit.MILLISECONDS),
                "Отправитель не должен получать уведомление о своём сообщении");

        session.disconnect();
        bobStompSession.disconnect();
        stompClient.stop();
    }

    private WebSocketStompClient createStompClient() {
        List<Transport> transports = List.of(new WebSocketTransport(new StandardWebSocketClient()));
        SockJsClient sockJsClient = new SockJsClient(transports);
        WebSocketStompClient stompClient = new WebSocketStompClient(sockJsClient);
        stompClient.setMessageConverter(new SimpleMessageConverter());
        stompClient.setTaskScheduler(new ConcurrentTaskScheduler());
        return stompClient;
    }

    private StompSession connectStomp(WebSocketStompClient stompClient, String base, UserSession userSession) throws Exception {
        String cookieHeader = userSession.cookies().getCookieStore().getCookies().stream()
                .map(c -> c.getName() + "=" + c.getValue())
                .reduce((a, b) -> a + "; " + b)
                .orElse("");
        WebSocketHttpHeaders handshakeHeaders = new WebSocketHttpHeaders();
        handshakeHeaders.add(HttpHeaders.COOKIE, cookieHeader);
        return stompClient.connectAsync(
                        base + "/gs-guide-websocket",
                        handshakeHeaders,
                        new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
    }

    private StompFrameHandler stringFrameHandler(BlockingQueue<String> queue) {
        return new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                queue.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        };
    }

    private UserSession signupAndLogin(String base, String login, String password) throws Exception {
        CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        HttpClient http = HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        HttpResponse<String> signupPage = http.send(
                HttpRequest.newBuilder(URI.create(base + "/signup")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        String signupToken = csrf(signupPage.body());
        HttpResponse<String> signupResponse = postForm(http, base + "/signup", Map.of(
                "login", login,
                "password", password,
                "passwordConfirm", password,
                "_csrf", signupToken
        ));
        assertEquals(302, signupResponse.statusCode(), signupResponse.body());

        HttpResponse<String> loginPage = http.send(
                HttpRequest.newBuilder(URI.create(base + "/login")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        String loginToken = csrf(loginPage.body());
        HttpResponse<String> loginResponse = postForm(http, base + "/login", Map.of(
                "username", login,
                "password", password,
                "_csrf", loginToken
        ));
        assertEquals(302, loginResponse.statusCode(), loginResponse.body());
        assertTrue(loginResponse.headers().firstValue("Location").orElse("").equals("/")
                        || !loginResponse.headers().firstValue("Location").orElse("").contains("error"),
                "Логин не удался: " + loginResponse.headers().firstValue("Location").orElse(""));
        return new UserSession(http, cookieManager);
    }

    private record UserSession(HttpClient http, CookieManager cookies) {
    }

    private HttpResponse<String> postForm(HttpClient http, String url, Map<String, String> form) throws Exception {
        String body = form.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                        + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .reduce((a, b) -> a + "&" + b)
                .orElse("");
        return http.send(
                HttpRequest.newBuilder(URI.create(url))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String csrf(String html) {
        Matcher matcher = CSRF_META.matcher(html);
        assertTrue(matcher.find(), "CSRF токен не найден");
        return matcher.group(1);
    }
}
