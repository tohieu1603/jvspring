package com.example.auth_service.application.command;

import com.example.auth_service.application.common.Command;
import com.example.auth_service.application.dto.AuthResponseDTO;

/**
 * Command for user registration (Write operation)
 * Represents the intent to create a new user
 */
public class RegisterUserCommand implements Command<AuthResponseDTO> {

    private final String username;
    private final String email;
    private final String password;
    private final String firstName;
    private final String lastName;

    public RegisterUserCommand(
        String username,
        String email,
        String password,
        String firstName,
        String lastName
    ) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }
}
