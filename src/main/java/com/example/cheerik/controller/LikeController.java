package com.example.cheerik.controller;

import com.example.cheerik.dto.LikeToggleResult;
import com.example.cheerik.service.LikeService;
import com.example.cheerik.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/like")
public class LikeController {
    private final UserService userService;
    private final LikeService likeService;

    public LikeController(UserService userService, LikeService likeService) {
        this.userService = userService;
        this.likeService = likeService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> like(@AuthenticationPrincipal UserDetails userDetails,
                                                    @RequestBody LikeRequest request) {
        if (request == null || request.id() == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Не указан id поста"));
        }
        var user = userService.getByLogin(userDetails.getUsername());
        LikeToggleResult result = likeService.toggleLike(user.getId(), request.id());
        return ResponseEntity.ok(Map.of(
                "color", result.liked() ? "red" : "grey",
                "count", result.count()
        ));
    }

    public record LikeRequest(Long id) {
    }
}
