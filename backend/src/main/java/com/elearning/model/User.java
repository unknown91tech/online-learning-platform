package com.elearning.model;

import com.elearning.common.Validate;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Abstract base class of all users (INHERITANCE + ABSTRACTION).
 *
 * Student, Instructor and Admin share id, name, email and password handling, so that code lives
 * here exactly once. Each subclass only adds what is specific to it and says which {@link Role} it has.
 *
 * Database mapping: single-table inheritance. All users live in one "users" table; the "role"
 * column tells Hibernate which subclass to create when a row is loaded.
 *
 * Note: the class is not "sealed" because Hibernate creates proxy subclasses for lazy loading.
 */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class User {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "users_seq")
    @SequenceGenerator(name = "users_seq", sequenceName = "users_seq", allocationSize = 50)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    /** ENCAPSULATION: only the BCrypt hash is stored, never the plain password. NULL = not activated. */
    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected User() {
        // for JPA
    }

    protected User(String firstName, String lastName, String email) {
        rename(firstName, lastName);
        changeEmail(email);
        this.createdAt = Instant.now();
    }

    /** Each subclass answers differently (POLYMORPHISM). */
    public abstract Role getRole();

    public void rename(String firstName, String lastName) {
        this.firstName = Validate.text(firstName, "First name", 100);
        this.lastName = Validate.text(lastName, "Last name", 100);
    }

    public void changeEmail(String email) {
        this.email = Validate.email(email);
    }

    /** The hash is produced by the PasswordEncoder (BCrypt, salted) in the service layer. */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isActivated() {
        return passwordHash != null;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public Long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    /** Only used by Spring Security to compare hashes at login. */
    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
