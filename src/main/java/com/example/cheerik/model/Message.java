package com.example.cheerik.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Date;

@Entity
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "from_id", nullable = false)
    private User from;

    @ManyToOne(optional = false)
    @JoinColumn(name = "to_id", nullable = false)
    private User to;

    @NotBlank(message = "Сообщение не может быть пустым!")
    @Size(max = 4000, message = "Сообщение не должно превышать 4000 символов")
    @Column(nullable = false, length = 4000)
    private String text;

    private Date date;

    @PrePersist
    void date() {
        if (this.date == null) {
            this.date = new Date();
        }
    }

    public Message(User from, User to, String text) {
        this.from = from;
        this.to = to;
        this.text = text;
    }

    public Message() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getFrom() {
        return from;
    }

    public void setFrom(User from) {
        this.from = from;
    }

    public User getTo() {
        return to;
    }

    public void setTo(User to) {
        this.to = to;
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
