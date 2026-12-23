package com.example.cheerik.service;

import com.example.cheerik.dto.PostDto;
import com.example.cheerik.model.Post;
import com.example.cheerik.model.User;
import com.example.cheerik.repository.PostRepository;
import com.example.cheerik.repository.UserRepository;
import com.example.cheerik.util.error.PostNotFoundException;
import com.example.cheerik.util.error.UserNotFoundException;
import com.example.cheerik.util.validation.ValidatorUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
public class PostService {
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final ValidatorUtil validatorUtil;

    public PostService(PostRepository postRepository,
                       UserRepository userRepository,
                       ValidatorUtil validatorUtil) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.validatorUtil = validatorUtil;
    }

    @Transactional(readOnly = true)
    public Post findPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new PostNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<PostDto> findAllByUser(Pageable pageable, Long userId) {
        return postRepository.findByUserIdOrderByIdDesc(userId, pageable)
                .map(PostDto::new);
    }

    @Transactional(readOnly = true)
    public Page<PostDto> findAllSubscriptionsPosts(Pageable pageable, Long userId) {
        return postRepository.findSubscriptionsPosts(userId, pageable)
                .map(PostDto::new);
    }

    @Transactional(readOnly = true)
    public Post getOwnedPost(Long postId, Long userId) {
        Post post = findPost(postId);
        if (post.getUser() == null || !post.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Вы не являетесь автором поста");
        }
        return post;
    }

    @Transactional(readOnly = true)
    public PostDto getOwnedPostDto(Long postId, Long userId) {
        return new PostDto(getOwnedPost(postId, userId));
    }

    @Transactional
    public Post createPost(Long userId, String text) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        final Post post = new Post(text == null ? null : text.trim(), new Date(), user);
        validatorUtil.validate(post);
        return postRepository.save(post);
    }

    @Transactional
    public Post updatePost(Long postId, Long userId, String text) {
        final Post currentPost = getOwnedPost(postId, userId);
        currentPost.setText(text == null ? null : text.trim());
        validatorUtil.validate(currentPost);
        return postRepository.save(currentPost);
    }

    @Transactional
    public Post deletePost(Long postId, Long userId) {
        final Post currentPost = getOwnedPost(postId, userId);
        postRepository.delete(currentPost);
        return currentPost;
    }
}
