package com.example.cheerik.service;

import com.example.cheerik.dto.MessageDto;
import com.example.cheerik.dto.UserDto;
import com.example.cheerik.model.Message;
import com.example.cheerik.model.User;
import com.example.cheerik.repository.MessageRepository;
import com.example.cheerik.repository.UserRepository;
import com.example.cheerik.util.error.UserNotFoundException;
import com.example.cheerik.util.validation.ValidatorUtil;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class MessageService {
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ValidatorUtil validatorUtil;
    private final SimpMessagingTemplate simpMessagingTemplate;

    public MessageService(MessageRepository messageRepository,
                          UserRepository userRepository,
                          ValidatorUtil validatorUtil,
                          SimpMessagingTemplate simpMessagingTemplate) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.validatorUtil = validatorUtil;
        this.simpMessagingTemplate = simpMessagingTemplate;
    }

    public static String topicFor(Long firstUserId, Long secondUserId) {
        long min = Math.min(firstUserId, secondUserId);
        long max = Math.max(firstUserId, secondUserId);
        return "chat-" + min + "-" + max;
    }

    @Transactional
    public MessageDto sendMessage(String fromLogin, String toLogin, String text) {
        User from = userRepository.findByLoginIgnoreCase(fromLogin)
                .orElseThrow(() -> new UserNotFoundException(fromLogin));
        if (toLogin == null || toLogin.isBlank()) {
            throw new UserNotFoundException("");
        }
        User to = userRepository.findByLoginIgnoreCase(toLogin.trim())
                .orElseThrow(() -> new UserNotFoundException(toLogin));
        final Message message = new Message(from, to, text == null ? null : text.trim());
        validatorUtil.validate(message);
        Message saved = messageRepository.saveAndFlush(message);
        MessageDto dto = new MessageDto(saved);
        simpMessagingTemplate.convertAndSend("/topic/" + topicFor(from.getId(), to.getId()), dto);
        if (!to.getId().equals(from.getId())) {
            simpMessagingTemplate.convertAndSendToUser(to.getUsername(), "/queue/notifications", dto);
        }
        return dto;
    }

    @Transactional(readOnly = true)
    public List<MessageDto> findChatMessages(Long userId, Long chatUserId) {
        return messageRepository.findChatMessages(userId, chatUserId).stream()
                .map(MessageDto::new)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<UserDto, MessageDto> findChats(Long userId) {
        Set<User> chatUsers = new LinkedHashSet<>();
        chatUsers.addAll(messageRepository.findUsersWhoWroteTo(userId));
        chatUsers.addAll(messageRepository.findUsersWrittenBy(userId));

        List<Map.Entry<UserDto, MessageDto>> entries = new ArrayList<>();
        for (User chatUser : chatUsers) {
            List<Message> lastMessages = messageRepository.findLastMessage(
                    userId, chatUser.getId(), PageRequest.of(0, 1));
            if (!lastMessages.isEmpty()) {
                entries.add(Map.entry(new UserDto(chatUser), new MessageDto(lastMessages.getFirst())));
            }
        }
        entries.sort(Comparator.comparing((Map.Entry<UserDto, MessageDto> e) -> e.getValue().getId()).reversed());

        Map<UserDto, MessageDto> chats = new LinkedHashMap<>();
        for (Map.Entry<UserDto, MessageDto> entry : entries) {
            chats.put(entry.getKey(), entry.getValue());
        }
        return chats;
    }
}
