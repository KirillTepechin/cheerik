package com.example.cheerik.controller;

import com.example.cheerik.dto.CommentDto;
import com.example.cheerik.dto.PostDto;
import com.example.cheerik.dto.UserDto;
import com.example.cheerik.service.CommentService;
import com.example.cheerik.service.LikeService;
import com.example.cheerik.service.PostService;
import com.example.cheerik.service.UserService;
import com.example.cheerik.util.PageUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/")
public class TimelineController {
    private final UserService userService;
    private final PostService postService;
    private final CommentService commentService;
    private final LikeService likeService;

    public TimelineController(UserService userService,
                              PostService postService,
                              CommentService commentService,
                              LikeService likeService) {
        this.userService = userService;
        this.postService = postService;
        this.commentService = commentService;
        this.likeService = likeService;
    }

    @GetMapping
    public String getTimeline(@RequestParam(defaultValue = "1") int page,
                              @RequestParam(defaultValue = "5") int size,
                              @AuthenticationPrincipal UserDetails userDetails,
                              Model model) {
        var user = userService.getByLogin(userDetails.getUsername());
        int safePage = PageUtils.page(page);
        int safeSize = PageUtils.size(size);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        final Page<PostDto> posts = postService.findAllSubscriptionsPosts(pageable, user.getId());

        model.addAttribute("posts", posts);
        model.addAttribute("totalPages", posts.getTotalPages());
        model.addAttribute("pages", PageUtils.pageNumbers(posts.getTotalPages()));
        model.addAttribute("userLikes", likeService.findLikedPostIds(user.getId()));
        model.addAttribute("userComments", commentService.findCommentedIds(user.getId()));
        model.addAttribute("commentDto", new CommentDto());
        return "index";
    }
}
