package com.example.cheerik.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class PostDto {
    private Long id;

    @NotBlank(message = "Текст не может быть пустым!")
    @Size(max = 2000, message = "Текст не должен превышать 2000 символов")
    private String text;

    private java.util.Date date;
    private UserDto user;
    private java.util.List<PostLikesDto> likes;
    private java.util.List<PostCommentsDto> comments;

    public PostDto() {
    }

    public PostDto(com.example.cheerik.model.Post post) {
        this.id = post.getId();
        this.text = post.getText();
        this.date = post.getDate();
        if (post.getUser() != null) {
            this.user = new UserDto(post.getUser());
        }
        this.likes = post.getLikes().stream().map(PostLikesDto::new).toList();
        this.comments = post.getComments().stream().map(PostCommentsDto::new).toList();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public java.util.Date getDate() {
        return date;
    }

    public void setDate(java.util.Date date) {
        this.date = date;
    }

    public UserDto getUser() {
        return user;
    }

    public void setUser(UserDto user) {
        this.user = user;
    }

    public java.util.List<PostLikesDto> getLikes() {
        return likes;
    }

    public void setLikes(java.util.List<PostLikesDto> likes) {
        this.likes = likes;
    }

    public java.util.List<PostCommentsDto> getComments() {
        return comments;
    }

    public void setComments(java.util.List<PostCommentsDto> comments) {
        this.comments = comments;
    }
}
