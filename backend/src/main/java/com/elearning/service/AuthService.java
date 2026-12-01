package com.elearning.service;

import com.elearning.exception.ConflictException;
import com.elearning.common.Validate;
import com.elearning.exception.NotFoundException;
import com.elearning.exception.ValidationException;
import com.elearning.model.Instructor;
import com.elearning.model.Role;
import com.elearning.model.Student;
import com.elearning.model.User;
import com.elearning.repository.UserRepository;
import com.elearning.security.CurrentUser;
import com.elearning.web.dto.AuthDtos.RegisterRequest;
import com.elearning.web.dto.AuthDtos.UserDto;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, CurrentUser currentUser) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    /**
     * Self-registration as a student or an instructor (no role given = student). Admin accounts can only be
     * created by another admin, so nobody can give themselves admin rights.
     * Factory: the requested role decides which User subclass is created.
     */
    @Transactional
    public UserDto register(RegisterRequest request) {
        Role role = request.role() == null ? Role.STUDENT : request.role();
        if (users.existsByEmailIgnoreCase(request.email().trim())) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = switch (role) {
            case STUDENT -> new Student(request.firstName(), request.lastName(), request.email(),
                    request.dateOfBirth());
            case INSTRUCTOR -> new Instructor(request.firstName(), request.lastName(), request.email(),
                    Validate.optionalText(request.department(), "Department", 100));
            case ADMIN -> throw new ValidationException("You can only register as a student or an instructor");
        };
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        return UserDto.from(users.save(user));
    }

    @Transactional(readOnly = true)
    public UserDto me() {
        long id = currentUser.id();
        return users.findById(id).map(UserDto::from).orElseThrow(() -> new NotFoundException("User", id));
    }
}
