package com.example.cheerik.repository;

import com.example.cheerik.model.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    @Query("select c.id from Comment c where c.user.id = :userId")
    List<Long> findCommentedIds(@Param("userId") Long userId);
}
