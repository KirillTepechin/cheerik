package com.example.cheerik.controller;

import com.example.cheerik.dto.CommentDto;
import com.example.cheerik.service.CommentService;
import com.example.cheerik.service.UserService;
import com.example.cheerik.util.RedirectUtils;
import jakarta.validation.Valid;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.stream.Collectors;

@Controller
@RequestMapping("/comment")
public class CommentController {
    private final UserService userService;
    private final CommentService commentService;

    public CommentController(UserService userService, CommentService commentService) {
        this.userService = userService;
        this.commentService = commentService;
    }

    @PostMapping("/add-comment/{id}")
    public String addComment(@PathVariable Long id,
                             @AuthenticationPrincipal UserDetails userDetails,
                             @ModelAttribute("commentDto") @Valid CommentDto commentDto,
                             BindingResult bindingResult,
                             RedirectAttributes redirectAttributes,
                             @RequestHeader(value = "Referer", required = false) String referer) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().stream()
                    .map(DefaultMessageSourceResolvable::getDefaultMessage)
                    .collect(Collectors.joining("\n")));
            return RedirectUtils.back(referer, "/");
        }
        var user = userService.getByLogin(userDetails.getUsername());
        commentService.createComment(user.getId(), id, commentDto.getText());
        return RedirectUtils.back(referer, "/");
    }

    @PostMapping("/delete-comment/{id}")
    public String deleteComment(@PathVariable Long id,
                                @AuthenticationPrincipal UserDetails userDetails,
                                @RequestHeader(value = "Referer", required = false) String referer) {
        var user = userService.getByLogin(userDetails.getUsername());
        commentService.deleteComment(id, user.getId());
        return RedirectUtils.back(referer, "/");
    }

    @GetMapping("/edit-comment/{id}")
    public String editComment(@PathVariable Long id,
                              Model model,
                              @AuthenticationPrincipal UserDetails userDetails) {
        var authUser = userService.getByLogin(userDetails.getUsername());
        var comment = commentService.getOwnedComment(id, authUser.getId());
        model.addAttribute("commentId", id);
        model.addAttribute("commentDto", new CommentDto(comment));
        return "edit-comment";
    }

    @PostMapping("/edit-comment/{id}")
    public String editComment(@PathVariable Long id,
                              @AuthenticationPrincipal UserDetails userDetails,
                              @ModelAttribute("commentDto") @Valid CommentDto commentDto,
                              BindingResult bindingResult,
                              Model model,
                              @RequestHeader(value = "Referer", required = false) String referer) {
        var authUser = userService.getByLogin(userDetails.getUsername());
        commentService.getOwnedComment(id, authUser.getId());
        if (bindingResult.hasErrors()) {
            model.addAttribute("commentId", id);
            model.addAttribute("errors", bindingResult.getAllErrors().stream()
                    .map(DefaultMessageSourceResolvable::getDefaultMessage)
                    .collect(Collectors.joining("\n")));
            return "edit-comment";
        }
        commentService.updateComment(id, authUser.getId(), commentDto.getText());
        String target = referer != null && referer.contains("/comment/edit-comment") ? null : referer;
        return RedirectUtils.back(target, "/");
    }
}
