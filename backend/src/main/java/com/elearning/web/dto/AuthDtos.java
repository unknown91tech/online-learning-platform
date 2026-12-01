package com.elearning.web.dto;

import com.elearning.model.Role;
import com.elearning.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Request/response objects for login and registration. Passwords never appear in responses. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password,
            @Past LocalDate dateOfBirth,
            Role role,                              // STUDENT (default) or INSTRUCTOR; ADMIN is refused
            @Size(max = 100) String department) {   // instructors only
    }

    public record UserDto(long id, Role role, String firstName, String lastName, String fullName, String email) {

        public static UserDto from(User user) {
            return new UserDto(user.getId(), user.getRole(), user.getFirstName(), user.getLastName(),
                    user.getFullName(), user.getEmail());
        }
    }
}
