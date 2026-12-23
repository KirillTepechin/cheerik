package com.example.cheerik.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UserSignupDto {
    @NotBlank(message = "Логин не может быть пустым!")
    @Size(min = 3, max = 64, message = "Логин должен быть от 3 до 64 символов")
    private String login;

    @NotBlank(message = "Пароль не может быть пустым!")
    @Size(min = 6, max = 64, message = "Пароль должен быть от 6 до 64 символов")
    private String password;

    @NotBlank(message = "Подтверждение пароля не может быть пустым!")
    @Size(min = 6, max = 64, message = "Пароль должен быть от 6 до 64 символов")
    private String passwordConfirm;

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPasswordConfirm() {
        return passwordConfirm;
    }

    public void setPasswordConfirm(String passwordConfirm) {
        this.passwordConfirm = passwordConfirm;
    }
}
