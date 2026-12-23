package com.example.cheerik;

import com.example.cheerik.dto.MessageDto;
import com.example.cheerik.dto.PostDto;
import com.example.cheerik.model.Comment;
import com.example.cheerik.model.Post;
import com.example.cheerik.model.User;
import com.example.cheerik.service.CommentService;
import com.example.cheerik.service.LikeService;
import com.example.cheerik.service.MessageService;
import com.example.cheerik.service.PostService;
import com.example.cheerik.service.UserService;
import com.example.cheerik.util.error.CommentNotFoundException;
import com.example.cheerik.util.validation.ValidationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class CheerikApplicationTests {
    @Autowired
    private UserService userService;
    @Autowired
    private PostService postService;
    @Autowired
    private CommentService commentService;
    @Autowired
    private LikeService likeService;
    @Autowired
    private MessageService messageService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void contextLoads() {
        assertNotNull(userService);
    }

    @Test
    void registrationValidationAndPasswordHashing() {
        User user = userService.createUser("  TestUser  ", "secret1", "secret1");
        assertEquals("TestUser", user.getUsername());
        assertFalse("secret1".equals(user.getPassword()));
        assertTrue(passwordEncoder.matches("secret1", user.getPassword()));

        assertThrows(ValidationException.class,
                () -> userService.createUser("testuser", "secret1", "secret1"));
        assertThrows(ValidationException.class,
                () -> userService.createUser("another", "secret1", "secret2"));
        assertThrows(ValidationException.class,
                () -> userService.createUser("bad login", "secret1", "secret1"));
        assertThrows(ValidationException.class,
                () -> userService.createUser("shortpass", "123", "123"));
    }

    @Test
    void socialFlowPostsLikesCommentsAndSubscriptions() {
        User alice = userService.createUser("alice_flow", "secret1", "secret1");
        User bob = userService.createUser("bob_flow", "secret1", "secret1");
        User charlie = userService.createUser("charlie_flow", "secret1", "secret1");

        userService.subscribe(bob.getId(), alice.getId());
        assertEquals(1, userService.countSubscriptions(bob.getId()));
        assertEquals(1, userService.countSubscribers(alice.getId()));
        assertEquals(List.of(alice.getId()), userService.getSubscriptionIds(bob.getId()));
        assertEquals(1, userService.findSubscriptions(1, 10, bob.getId()).getTotalElements());
        assertEquals("alice_flow", userService.findSubscriptions(1, 10, bob.getId()).getContent().getFirst().getLogin());
        assertEquals("bob_flow", userService.findSubscribers(1, 10, alice.getId()).getContent().getFirst().getLogin());
        assertThrows(ValidationException.class, () -> userService.subscribe(bob.getId(), bob.getId()));

        Post post = postService.createPost(alice.getId(), "  Первый пост  ");
        assertEquals("Первый пост", post.getText());

        Page<PostDto> bobTimeline = postService.findAllSubscriptionsPosts(PageRequest.of(0, 10), bob.getId());
        assertEquals(1, bobTimeline.getTotalElements());
        assertEquals("alice_flow", bobTimeline.getContent().getFirst().getUser().getLogin());

        Page<PostDto> charlieTimeline = postService.findAllSubscriptionsPosts(PageRequest.of(0, 10), charlie.getId());
        assertEquals(0, charlieTimeline.getTotalElements());

        var liked = likeService.toggleLike(bob.getId(), post.getId());
        assertTrue(liked.liked());
        assertEquals(1L, liked.count());
        var unliked = likeService.toggleLike(bob.getId(), post.getId());
        assertFalse(unliked.liked());
        assertEquals(0L, unliked.count());
        assertTrue(likeService.findLikedPostIds(bob.getId()).isEmpty());

        assertEquals(1L, likeService.toggleLike(bob.getId(), post.getId()).count());
        assertEquals(List.of(post.getId()), likeService.findLikedPostIds(bob.getId()));

        Comment comment = commentService.createComment(bob.getId(), post.getId(), "Отличный пост!");
        assertEquals(List.of(comment.getId()), commentService.findCommentedIds(bob.getId()));
        assertThrows(AccessDeniedException.class,
                () -> commentService.updateComment(comment.getId(), alice.getId(), "Чужое редактирование"));
        assertThrows(AccessDeniedException.class,
                () -> commentService.deleteComment(comment.getId(), alice.getId()));
        commentService.updateComment(comment.getId(), bob.getId(), "Обновлённый комментарий");
        assertEquals("Обновлённый комментарий", commentService.findComment(comment.getId()).getText());

        assertThrows(AccessDeniedException.class,
                () -> postService.updatePost(post.getId(), bob.getId(), "Чужое редактирование"));
        assertThrows(AccessDeniedException.class,
                () -> postService.deletePost(post.getId(), bob.getId()));
        postService.updatePost(post.getId(), alice.getId(), "Обновлённый пост");

        PostDto owned = postService.getOwnedPostDto(post.getId(), alice.getId());
        assertEquals("Обновлённый пост", owned.getText());
        assertNotNull(owned.getLikes());
        assertEquals(1, owned.getComments().size());

        Page<PostDto> profilePosts = postService.findAllByUser(PageRequest.of(0, 10), alice.getId());
        PostDto dto = profilePosts.getContent().getFirst();
        assertEquals("Обновлённый пост", dto.getText());
        assertEquals(1, dto.getLikes().size());
        assertEquals(1, dto.getComments().size());
        assertEquals("bob_flow", dto.getComments().getFirst().getUserLogin());

        commentService.deleteComment(comment.getId(), bob.getId());
        assertThrows(CommentNotFoundException.class, () -> commentService.findComment(comment.getId()));

        postService.deletePost(post.getId(), alice.getId());
        assertEquals(0, postService.findAllByUser(PageRequest.of(0, 10), alice.getId()).getTotalElements());
    }

    @Test
    void chatFlowAndMessageValidation() {
        User first = userService.createUser("chat_first", "secret1", "secret1");
        User second = userService.createUser("chat_second", "secret1", "secret1");

        MessageDto firstMessage = messageService.sendMessage(first.getUsername(), second.getUsername(), "  Привет  ");
        assertEquals("Привет", firstMessage.getText());
        assertNotNull(firstMessage.getId());
        assertNotNull(firstMessage.getDate());
        assertEquals(first.getFilename(), firstMessage.getUserFilename());

        messageService.sendMessage(second.getUsername(), first.getUsername(), "И тебе привет");

        List<MessageDto> messages = messageService.findChatMessages(first.getId(), second.getId());
        assertEquals(2, messages.size());
        assertEquals("chat_first", messages.getFirst().getFrom());
        assertEquals("chat_second", messages.getLast().getFrom());

        Map<?, MessageDto> firstChats = messageService.findChats(first.getId());
        assertEquals(1, firstChats.size());
        assertEquals("И тебе привет", firstChats.values().iterator().next().getText());

        assertThrows(ValidationException.class,
                () -> messageService.sendMessage(first.getUsername(), second.getUsername(), "   "));
        assertEquals(MessageService.topicFor(first.getId(), second.getId()),
                MessageService.topicFor(second.getId(), first.getId()));
    }

    @Test
    void profileUpdateHashesPasswordAndStoresAvatarSafely() throws Exception {
        User user = userService.createUser("avatar_user", "secret1", "secret1");
        MockMultipartFile avatar = new MockMultipartFile(
                "file", "мой аватар.PNG", "image/png", new byte[]{1, 2, 3, 4});
        User updated = userService.updateProfile(user.getId(), "newpass1", avatar);

        assertTrue(passwordEncoder.matches("newpass1", updated.getPassword()));
        assertNotNull(updated.getFilename());
        assertTrue(updated.getFilename().endsWith(".png"));
        Path stored = userService.getUploadDir().resolve(updated.getFilename());
        assertTrue(Files.exists(stored));
        Files.deleteIfExists(stored);

        MockMultipartFile badFile = new MockMultipartFile(
                "file", "script.exe", "application/octet-stream", new byte[]{1});
        assertThrows(ValidationException.class,
                () -> userService.updateProfile(user.getId(), "", badFile));
        assertThrows(ValidationException.class,
                () -> userService.updateProfile(user.getId(), "123", null));
    }
}
