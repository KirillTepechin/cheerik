package com.example.cheerik.util.error;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String login) {
        super(String.format("Пользователь '%s' не найден!", login));
    }

    public UserNotFoundException(Long id) {
        super(String.format("Пользователь с id [%s] не найден!", id));
    }
}
