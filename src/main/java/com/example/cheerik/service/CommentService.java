package com.example.cheerik.service;

import com.example.cheerik.model.Comment;
import com.example.cheerik.model.Post;
import com.example.cheerik.model.User;
import com.example.cheerik.repository.CommentRepository;
import com.example.cheerik.repository.PostRepository;
import com.example.cheerik.repository.UserRepository;
import com.example.cheerik.util.error.CommentNotFoundException;
import com.example.cheerik.util.error.PostNotFoundException;
import com.example.cheerik.util.error.UserNotFoundException;
import com.example.cheerik.util.validation.ValidatorUtil;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
public class CommentService {
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final ValidatorUtil validatorUtil;

    public CommentService(CommentRepository commentRepository,
                          PostRepository postRepository,
                          UserRepository userRepository,
                          ValidatorUtil validatorUtil) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.validatorUtil = validatorUtil;
    }

    @Transactional(readOnly = true)
    public Comment findComment(Long id) {
        return commentRepository.findById(id)
                .orElseThrow(() -> new CommentNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Comment getOwnedComment(Long id, Long userId) {
        Comment comment = findComment(id);
        if (comment.getUser() == null || !comment.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Вы не являетесь автором комментария");
        }
        return comment;
    }

    @Transactional
    public Comment createComment(Long userId, Long postId, String text) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException(postId));
        final Comment comment = new Comment(user, post, text == null ? null : text.trim(), new Date());
        validatorUtil.validate(comment);
        return commentRepository.save(comment);
    }

    @Transactional
    public Comment updateComment(Long id, Long userId, String text) {
        final Comment currentComment = getOwnedComment(id, userId);
        currentComment.setText(text == null ? null : text.trim());
        validatorUtil.validate(currentComment);
        return commentRepository.save(currentComment);
    }

    @Transactional
    public Comment deleteComment(Long id, Long userId) {
        final Comment currentComment = getOwnedComment(id, userId);
        commentRepository.delete(currentComment);
        return currentComment;
    }

    @Transactional(readOnly = true)
    public List<Long> findCommentedIds(Long userId) {
        return commentRepository.findCommentedIds(userId);
    }
}
