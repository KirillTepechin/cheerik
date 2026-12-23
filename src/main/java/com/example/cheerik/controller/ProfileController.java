package com.example.cheerik.controller;

import com.example.cheerik.dto.CommentDto;
import com.example.cheerik.dto.PostDto;
import com.example.cheerik.dto.UserDto;
import com.example.cheerik.service.CommentService;
import com.example.cheerik.service.LikeService;
import com.example.cheerik.service.PostService;
import com.example.cheerik.service.UserService;
import com.example.cheerik.util.PageUtils;
import com.example.cheerik.util.RedirectUtils;
import com.example.cheerik.util.validation.ValidationException;
import jakarta.validation.Valid;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.util.stream.Collectors;

@Controller
@RequestMapping("/profile")
public class ProfileController {
    private final UserService userService;
    private final PostService postService;
    private final CommentService commentService;
    private final LikeService likeService;

    public ProfileController(UserService userService,
                             PostService postService,
                             CommentService commentService,
                             LikeService likeService) {
        this.userService = userService;
        this.postService = postService;
        this.commentService = commentService;
        this.likeService = likeService;
    }

    @GetMapping
    public String getPosts(Model model, @AuthenticationPrincipal UserDetails userDetails,
                           @RequestParam(defaultValue = "1") int page,
                           @RequestParam(defaultValue = "5") int size) {
        var user = userService.getByLogin(userDetails.getUsername());
        int safePage = PageUtils.page(page);
        int safeSize = PageUtils.size(size);
        Pageable pageable = PageRequest.of(safePage - 1, safeSize);
        final Page<PostDto> posts = postService.findAllByUser(pageable, user.getId());

        model.addAttribute("userLikes", likeService.findLikedPostIds(user.getId()));
        model.addAttribute("userComments", commentService.findCommentedIds(user.getId()));
        model.addAttribute("pages", PageUtils.pageNumbers(posts.getTotalPages()));
        model.addAttribute("totalPages", posts.getTotalPages());
        model.addAttribute("userDto", new UserDto(user));
        model.addAttribute("subscriptionsCount", userService.countSubscriptions(user.getId()));
        model.addAttribute("subscribersCount", userService.countSubscribers(user.getId()));
        model.addAttribute("commentDto", new CommentDto());
        model.addAttribute("posts", posts);
        return "profile";
    }

    @GetMapping("/create-post")
    public String createPost(Model model) {
        model.addAttribute("postDto", new PostDto());
        return "create-post";
    }

    @PostMapping("/create-post")
    public String createPost(@AuthenticationPrincipal UserDetails userDetails,
                             @ModelAttribute("postDto") @Valid PostDto postDto,
                             BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errors", errors(bindingResult));
            return "create-post";
        }
        var user = userService.getByLogin(userDetails.getUsername());
        postService.createPost(user.getId(), postDto.getText());
        return "redirect:/profile";
    }

    @GetMapping("/edit-post/{id}")
    public String editPost(@PathVariable Long id,
                           Model model,
                           @AuthenticationPrincipal UserDetails userDetails) {
        var authUser = userService.getByLogin(userDetails.getUsername());
        var postDto = postService.getOwnedPostDto(id, authUser.getId());
        model.addAttribute("postId", id);
        model.addAttribute("postDto", postDto);
        return "edit-post";
    }

    @PostMapping("/edit-post/{id}")
    public String editPost(@PathVariable Long id,
                           @AuthenticationPrincipal UserDetails userDetails,
                           @ModelAttribute("postDto") @Valid PostDto postDto,
                           BindingResult bindingResult,
                           Model model) {
        var authUser = userService.getByLogin(userDetails.getUsername());
        postService.getOwnedPost(id, authUser.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("postId", id);
            model.addAttribute("errors", errors(bindingResult));
            return "edit-post";
        }
        postService.updatePost(id, authUser.getId(), postDto.getText());
        return "redirect:/profile";
    }

    @PostMapping("/delete-post/{id}")
    public String deletePost(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails) {
        var authUser = userService.getByLogin(userDetails.getUsername());
        postService.deletePost(id, authUser.getId());
        return "redirect:/profile";
    }

    @GetMapping("/edit-profile")
    public String getProfile(Model model, @AuthenticationPrincipal UserDetails userDetails) {
        var user = userService.getByLogin(userDetails.getUsername());
        model.addAttribute("userDto", new UserDto(user));
        return "edit-profile";
    }

    @PostMapping("/edit-profile")
    public String editProfile(@AuthenticationPrincipal UserDetails userDetails,
                              @RequestParam(required = false) String password,
                              @RequestParam(value = "file", required = false) MultipartFile file,
                              Model model) {
        var user = userService.getByLogin(userDetails.getUsername());
        try {
            userService.updateProfile(user.getId(), password, file);
        } catch (ValidationException e) {
            model.addAttribute("userDto", new UserDto(user));
            model.addAttribute("errors", e.getMessage());
            return "edit-profile";
        }
        return "redirect:/profile";
    }

    @GetMapping("/subscribers")
    public String getSubscribersList(@AuthenticationPrincipal UserDetails userDetails,
                                     Model model,
                                     @RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "5") int size) {
        var user = userService.getByLogin(userDetails.getUsername());
        int safePage = PageUtils.page(page);
        int safeSize = PageUtils.size(size);
        final Page<UserDto> users = userService.findSubscribers(safePage, safeSize, user.getId());

        model.addAttribute("pages", PageUtils.pageNumbers(users.getTotalPages()));
        model.addAttribute("totalPages", users.getTotalPages());
        model.addAttribute("users", users);
        model.addAttribute("userSubscriptions", userService.getSubscriptionIds(user.getId()));
        return "subscribers";
    }

    @GetMapping("/subscriptions")
    public String getSubscriptionsList(@AuthenticationPrincipal UserDetails userDetails,
                                       Model model,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "5") int size) {
        var user = userService.getByLogin(userDetails.getUsername());
        int safePage = PageUtils.page(page);
        int safeSize = PageUtils.size(size);
        final Page<UserDto> users = userService.findSubscriptions(safePage, safeSize, user.getId());

        model.addAttribute("pages", PageUtils.pageNumbers(users.getTotalPages()));
        model.addAttribute("totalPages", users.getTotalPages());
        model.addAttribute("users", users);
        return "subscriptions";
    }

    private static String errors(BindingResult bindingResult) {
        return bindingResult.getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("\n"));
    }
}
