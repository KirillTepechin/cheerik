package com.example.cheerik.repository;

import com.example.cheerik.model.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LikeRepository extends JpaRepository<Like, Long> {
    Optional<Like> findByUserIdAndPostId(Long userId, Long postId);

    long countByPostId(Long postId);

    @Query("select l.post.id from Like l where l.user.id = :userId")
    List<Long> findLikedPostIds(@Param("userId") Long userId);
}
