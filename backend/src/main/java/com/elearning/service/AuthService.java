package com.elearning.service;

import com.elearning.exception.ConflictException;
import com.elearning.exception.NotFoundException;
import com.elearning.model.Student;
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

    /** Self-registration is only possible as a student. Instructors and admins are created by an admin. */
    @Transactional
    public UserDto registerStudent(RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email().trim())) {
            throw new ConflictException("An account with this email already exists");
        }
        Student student = new Student(request.firstName(), request.lastName(), request.email(),
                request.dateOfBirth());
        student.setPasswordHash(passwordEncoder.encode(request.password()));
        return UserDto.from(users.save(student));
    }

    @Transactional(readOnly = true)
    public UserDto me() {
        long id = currentUser.id();
        return users.findById(id).map(UserDto::from).orElseThrow(() -> new NotFoundException("User", id));
    }
}
