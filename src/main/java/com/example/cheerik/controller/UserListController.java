package com.example.cheerik.controller;

import com.example.cheerik.dto.UserDto;
import com.example.cheerik.service.UserService;
import com.example.cheerik.util.PageUtils;
import com.example.cheerik.util.RedirectUtils;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/users")
public class UserListController {
    private final UserService userService;

    public UserListController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String getUsers(@RequestParam(defaultValue = "1") int page,
                           @RequestParam(defaultValue = "5") int size,
                           @AuthenticationPrincipal UserDetails userDetails,
                           Model model) {
        int safePage = PageUtils.page(page);
        int safeSize = PageUtils.size(size);
        final Page<UserDto> users = userService.findAllPages(safePage, safeSize);

        var currentUser = userService.getByLogin(userDetails.getUsername());
        model.addAttribute("users", users);
        model.addAttribute("currentUserDto", new UserDto(currentUser));
        model.addAttribute("userSubscriptions", userService.getSubscriptionIds(currentUser.getId()));
        model.addAttribute("pages", PageUtils.pageNumbers(users.getTotalPages()));
        model.addAttribute("totalPages", users.getTotalPages());
        return "users";
    }

    @PostMapping("/subscribe/{login}")
    public String subscribe(@AuthenticationPrincipal UserDetails userDetails,
                            @PathVariable String login,
                            @RequestHeader(value = "Referer", required = false) String referer) {
        var currentUser = userService.getByLogin(userDetails.getUsername());
        var target = userService.getByLogin(login);
        userService.subscribe(currentUser.getId(), target.getId());
        return RedirectUtils.back(referer, "/users");
    }

    @PostMapping("/unsubscribe/{login}")
    public String unsubscribe(@AuthenticationPrincipal UserDetails userDetails,
                              @PathVariable String login,
                              @RequestHeader(value = "Referer", required = false) String referer) {
        var currentUser = userService.getByLogin(userDetails.getUsername());
        var target = userService.getByLogin(login);
        userService.unsubscribe(currentUser.getId(), target.getId());
        return RedirectUtils.back(referer, "/users");
    }
}
