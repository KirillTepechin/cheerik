package com.example.cheerik.dto;

import com.example.cheerik.model.Comment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Date;

public class CommentDto {
    private Long id;

    @NotBlank(message = "Текст не может быть пустым!")
    @Size(max = 2000, message = "Комментарий не должен превышать 2000 символов")
    private String text;

    private Date date;

    public CommentDto() {
    }

    public CommentDto(Comment comment) {
        this.id = comment.getId();
        this.text = comment.getText();
        this.date = comment.getDate();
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
}
