let stompClient = null;
let chatTo = null;
let chatFrom = null;

function setChatStatus(state, text) {
    const statusEl = document.getElementById('chatStatus');
    if (!statusEl) {
        return;
    }
    statusEl.classList.remove('online', 'offline');
    if (state) {
        statusEl.classList.add(state);
    }
    const label = statusEl.querySelector('.status-text');
    if (label) {
        label.textContent = text;
    }
}

function setSendEnabled(enabled) {
    const sendButton = document.getElementById('send');
    if (sendButton) {
        sendButton.disabled = !enabled;
    }
}

function formatMessageTime(value) {
    if (!value) {
        return '';
    }
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
        return '';
    }
    return date.toLocaleTimeString('ru-RU', {hour: '2-digit', minute: '2-digit'});
}

function appendMessage(message) {
    const list = document.getElementById('greetings');
    if (!list) {
        return;
    }
    const emptyState = document.getElementById('emptyChat');
    if (emptyState) {
        emptyState.remove();
    }

    const row = document.createElement('div');
    row.className = 'message-row' + (message.from === chatFrom ? ' message-own' : '');

    const avatar = document.createElement('div');
    avatar.className = 'avatar avatar-xs';
    const img = document.createElement('img');
    img.src = message.userFilename
        ? '/img/' + encodeURIComponent(message.userFilename)
        : '/img/default.jpg';
    img.alt = '';
    avatar.appendChild(img);

    const content = document.createElement('div');
    content.className = 'message-content';

    const bubble = document.createElement('div');
    bubble.className = 'message-bubble';
    bubble.textContent = message.text;
    content.appendChild(bubble);

    const time = formatMessageTime(message.date);
    if (time) {
        const meta = document.createElement('div');
        meta.className = 'message-meta';
        meta.textContent = time;
        content.appendChild(meta);
    }

    row.append(avatar, content);
    list.appendChild(row);

    const input = document.getElementById('messageText');
    if (input) {
        input.value = '';
        input.focus();
    }
    list.scrollTop = list.scrollHeight;
}

function connectChat(topic, to, from) {
    chatTo = to;
    chatFrom = from;
    setChatStatus('', 'Подключение…');
    setSendEnabled(false);

    const socket = new SockJS('/gs-guide-websocket');
    stompClient = Stomp.over(socket);
    stompClient.connect({}, function () {
        setChatStatus('online', 'В сети');
        setSendEnabled(true);
        stompClient.subscribe('/topic/' + topic, function (frame) {
            appendMessage(JSON.parse(frame.body));
        });
    }, function (error) {
        console.error('Ошибка WebSocket', error);
        setChatStatus('offline', 'Нет соединения');
        setSendEnabled(false);
    });
}

function disconnectChat() {
    if (stompClient) {
        try {
            stompClient.disconnect();
        } catch (e) {
            console.debug('WebSocket уже закрыт', e);
        }
        stompClient = null;
    }
}

document.addEventListener('DOMContentLoaded', function () {
    const root = document.getElementById('chatRoot');
    if (!root) {
        return;
    }
    const list = document.getElementById('greetings');
    if (list) {
        list.scrollTop = list.scrollHeight;
    }
    connectChat(root.dataset.topic, root.dataset.to, root.dataset.from);

    const form = document.getElementById('messageForm');
    if (form) {
        form.addEventListener('submit', function (e) {
            e.preventDefault();
            const input = document.getElementById('messageText');
            const text = input.value.trim();
            if (!text || !stompClient || !stompClient.connected) {
                return;
            }
            stompClient.send('/app/chat', {'content-type': 'application/json'},
                JSON.stringify({to: chatTo, text: text}));
        });
    }
});

window.addEventListener('beforeunload', disconnectChat);
