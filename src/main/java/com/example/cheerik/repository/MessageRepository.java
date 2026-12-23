package com.example.cheerik.repository;

import com.example.cheerik.model.Message;
import com.example.cheerik.model.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    @Query("""
            select m from Message m
            where (m.from.id = :userId and m.to.id = :chatId)
               or (m.from.id = :chatId and m.to.id = :userId)
            order by m.id asc
            """)
    List<Message> findChatMessages(@Param("userId") Long userId, @Param("chatId") Long chatId);

    @Query("""
            select m from Message m
            where (m.from.id = :userId and m.to.id = :chatId)
               or (m.from.id = :chatId and m.to.id = :userId)
            order by m.id desc
            """)
    List<Message> findLastMessage(@Param("userId") Long userId, @Param("chatId") Long chatId, Pageable pageable);

    @Query("select distinct m.from from Message m where m.to.id = :userId")
    List<User> findUsersWhoWroteTo(@Param("userId") Long userId);

    @Query("select distinct m.to from Message m where m.from.id = :userId")
    List<User> findUsersWrittenBy(@Param("userId") Long userId);
}
