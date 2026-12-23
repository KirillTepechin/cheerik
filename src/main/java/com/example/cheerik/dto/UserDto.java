package com.example.cheerik.dto;

import com.example.cheerik.model.User;

import java.util.Objects;

public class UserDto {
    private final Long id;
    private final String login;
    private final String filename;

    public UserDto(User user) {
        this.id = user.getId();
        this.login = user.getUsername();
        this.filename = user.getFilename();
    }

    public Long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getFilename() {
        return filename;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserDto userDto)) return false;
        return Objects.equals(id, userDto.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
