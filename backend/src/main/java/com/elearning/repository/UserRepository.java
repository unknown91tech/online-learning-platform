package com.elearning.repository;

import com.elearning.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    /** All registered emails in lower case - used by the importer to detect duplicates quickly. */
    @Query("select lower(u.email) from User u")
    List<String> findAllEmails();

    /** Current password hash; empty if the user was deleted or has no password. Used to end stale sessions. */
    @Query("select u.passwordHash from User u where u.id = :id")
    Optional<String> findPasswordHashById(@Param("id") long id);
}
