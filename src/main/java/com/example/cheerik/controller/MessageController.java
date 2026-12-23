package com.example.cheerik.controller;

import com.example.cheerik.dto.MessageDto;
import com.example.cheerik.dto.UserDto;
import com.example.cheerik.service.MessageService;
import com.example.cheerik.service.UserService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;

@Controller
public class MessageController {
    private final UserService userService;
    private final MessageService messageService;

    public MessageController(UserService userService, MessageService messageService) {
        this.userService = userService;
        this.messageService = messageService;
    }

    @GetMapping("/chats")
    public String getChats(@AuthenticationPrincipal UserDetails userDetails,
                           @RequestParam(required = false) String q,
                           Model model) {
        var currentUser = userService.getByLogin(userDetails.getUsername());
        model.addAttribute("user", new UserDto(currentUser));
        model.addAttribute("chats", messageService.findChats(currentUser.getId()));
        model.addAttribute("contacts", userService.findContacts(q, currentUser.getId()));
        model.addAttribute("q", q == null ? "" : q.trim());
        return "chats";
    }

    @GetMapping("/chat/{to}")
    public String getMessages(@AuthenticationPrincipal UserDetails userDetails,
                              @PathVariable String to,
                              Model model) {
        var currentUser = userService.getByLogin(userDetails.getUsername());
        var user = userService.getByLogin(to);
        var messages = messageService.findChatMessages(currentUser.getId(), user.getId());

        model.addAttribute("messages", messages);
        model.addAttribute("to", user.getUsername());
        model.addAttribute("from", currentUser.getUsername());
        model.addAttribute("toUser", new UserDto(user));
        model.addAttribute("chats", messageService.findChats(currentUser.getId()));
        model.addAttribute("topic", MessageService.topicFor(currentUser.getId(), user.getId()));
        return "chat";
    }

    @MessageMapping("/chat")
    public void sendMessage(@Payload MessageDto messageDto, Principal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Пользователь не авторизован");
        }
        messageService.sendMessage(principal.getName(), messageDto.getTo(), messageDto.getText());
    }
}
