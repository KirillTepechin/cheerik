package com.example.cheerik.repository;

import com.example.cheerik.dto.UserDto;
import com.example.cheerik.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByLoginIgnoreCase(String login);

    boolean existsByLoginIgnoreCase(String login);

    @Query("""
            select new com.example.cheerik.dto.UserDto(u)
            from User u join u.subscribers s
            where s.id = :userId
            order by u.id
            """)
    Page<UserDto> findSubscriptions(Pageable pageable, @Param("userId") Long userId);

    @Query("""
            select new com.example.cheerik.dto.UserDto(u)
            from User u join u.subscriptions s
            where s.id = :userId
            order by u.id
            """)
    Page<UserDto> findSubscribers(Pageable pageable, @Param("userId") Long userId);

    @Query("select s.id from User u join u.subscriptions s where u.id = :userId")
    List<Long> findSubscriptionIds(@Param("userId") Long userId);

    @Query("select s.id from User u join u.subscribers s where u.id = :userId")
    List<Long> findSubscriberIds(@Param("userId") Long userId);

    @Query("select count(s) from User u join u.subscriptions s where u.id = :userId")
    long countSubscriptions(@Param("userId") Long userId);

    @Query("select count(s) from User u join u.subscribers s where u.id = :userId")
    long countSubscribers(@Param("userId") Long userId);

    @Query("""
            select new com.example.cheerik.dto.UserDto(u)
            from User u
            where u.id <> :currentUserId
              and lower(u.login) like :pattern
            order by u.login
            """)
    List<UserDto> findContacts(Pageable pageable,
                               @Param("pattern") String pattern,
                               @Param("currentUserId") Long currentUserId);
}
