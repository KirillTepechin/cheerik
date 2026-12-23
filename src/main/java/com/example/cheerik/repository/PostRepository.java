package com.example.cheerik.repository;

import com.example.cheerik.model.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {
    Page<Post> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    @Query("""
            select p from Post p
            where p.user.id in (
                select s.id from User u join u.subscriptions s where u.id = :userId
            )
            order by p.id desc
            """)
    Page<Post> findSubscriptionsPosts(@Param("userId") Long userId, Pageable pageable);
}
