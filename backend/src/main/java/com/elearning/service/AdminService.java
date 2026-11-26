package com.elearning.service;

import com.elearning.common.PageResult;
import com.elearning.exception.ConflictException;
import com.elearning.exception.NotFoundException;
import com.elearning.exception.ValidationException;
import com.elearning.model.Admin;
import com.elearning.model.Instructor;
import com.elearning.model.Student;
import com.elearning.model.User;
import com.elearning.query.AdminQueries;
import com.elearning.query.AdminQueries.UserRow;
import com.elearning.repository.UserRepository;
import com.elearning.security.CurrentUser;
import com.elearning.web.dto.AdminDtos.CreateUserRequest;
import com.elearning.web.dto.AuthDtos.UserDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/** User management for admins: search/filter/sort users, create accounts, activate, delete. */
@Service
public class AdminService {

    private final UserRepository users;
    private final AdminQueries adminQueries;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final JdbcTemplate jdbc;

    public AdminService(UserRepository users, AdminQueries adminQueries, PasswordEncoder passwordEncoder,
                        CurrentUser currentUser, JdbcTemplate jdbc) {
        this.users = users;
        this.adminQueries = adminQueries;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> stats() {
        return adminQueries.platformCounts();
    }

    @Transactional(readOnly = true)
    public PageResult<UserRow> searchUsers(String search, String role, String sort, int page, int size) {
        int safeSize = Math.max(1, Math.min(size, 100));
        return adminQueries.searchUsers(search, role, sort, Math.max(0, page), safeSize);
    }

    /** Creates a user of any role. Which subclass is created depends on the role (factory). */
    @Transactional
    public UserDto createUser(CreateUserRequest r) {
        if (users.existsByEmailIgnoreCase(r.email().trim())) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = switch (r.role()) {
            case STUDENT -> new Student(r.firstName(), r.lastName(), r.email(), r.dateOfBirth());
            case INSTRUCTOR -> new Instructor(r.firstName(), r.lastName(), r.email(), r.department());
            case ADMIN -> new Admin(r.firstName(), r.lastName(), r.email());
        };
        user.setPasswordHash(passwordEncoder.encode(r.password()));
        return UserDto.from(users.save(user));
    }

    /** Activates an imported account (or resets a password). */
    @Transactional
    public void setPassword(long userId, String password) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        user.setPasswordHash(passwordEncoder.encode(password));
    }

    @Transactional
    public void deleteUser(long userId) {
        if (userId == currentUser.id()) {
            throw new ValidationException("You cannot delete your own account");
        }
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        Integer courses = jdbc.queryForObject("SELECT COUNT(*) FROM course WHERE instructor_id = ?",
                Integer.class, userId);
        if (courses != null && courses > 0) {
            throw new ConflictException("This instructor still teaches " + courses
                    + " course(s). Delete or reassign them first.");
        }
        users.delete(user);
    }
}
