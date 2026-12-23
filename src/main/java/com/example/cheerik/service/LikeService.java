package com.example.cheerik.service;

import com.example.cheerik.dto.LikeToggleResult;
import com.example.cheerik.model.Like;
import com.example.cheerik.model.Post;
import com.example.cheerik.model.User;
import com.example.cheerik.repository.LikeRepository;
import com.example.cheerik.repository.PostRepository;
import com.example.cheerik.repository.UserRepository;
import com.example.cheerik.util.error.PostNotFoundException;
import com.example.cheerik.util.error.UserNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class LikeService {
    private final LikeRepository likeRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;

    public LikeService(LikeRepository likeRepository,
                       PostRepository postRepository,
                       UserRepository userRepository) {
        this.likeRepository = likeRepository;
        this.postRepository = postRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public LikeToggleResult toggleLike(Long userId, Long postId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException(postId));
        Optional<Like> existing = likeRepository.findByUserIdAndPostId(userId, postId);
        boolean liked;
        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            liked = false;
        } else {
            likeRepository.save(new Like(user, post));
            liked = true;
        }
        long count = likeRepository.countByPostId(postId);
        return new LikeToggleResult(liked, count);
    }

    @Transactional(readOnly = true)
    public List<Long> findLikedPostIds(Long userId) {
        return likeRepository.findLikedPostIds(userId);
    }
}
