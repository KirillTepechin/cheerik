package com.example.cheerik.dto;

import com.example.cheerik.model.Comment;

import java.util.Date;

public class PostCommentsDto {
    private Long id;
    private String text;
    private Date date;
    private String userLogin;
    private String userFilename;

    public PostCommentsDto() {
    }

    public PostCommentsDto(Comment comment) {
        this.id = comment.getId();
        this.text = comment.getText();
        this.date = comment.getDate();
        if (comment.getUser() != null) {
            this.userLogin = comment.getUser().getUsername();
            this.userFilename = comment.getUser().getFilename();
        }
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

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }

    public String getUserLogin() {
        return userLogin;
    }

    public void setUserLogin(String userLogin) {
        this.userLogin = userLogin;
    }

    public String getUserFilename() {
        return userFilename;
    }

    public void setUserFilename(String userFilename) {
        this.userFilename = userFilename;
    }
}
