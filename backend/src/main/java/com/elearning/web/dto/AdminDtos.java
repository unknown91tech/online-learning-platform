package com.elearning.web.dto;

import com.elearning.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record CreateUserRequest(
            @NotNull Role role,
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password,
            @Size(max = 100) String department,
            LocalDate dateOfBirth) {
    }

    public record SetPasswordRequest(
            @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password) {
    }
}
