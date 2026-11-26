package com.elearning.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;

@Entity
@DiscriminatorValue("STUDENT")
public class Student extends User {

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    protected Student() {
    }

    public Student(String firstName, String lastName, String email, LocalDate dateOfBirth) {
        super(firstName, lastName, email);
        this.dateOfBirth = dateOfBirth;
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }
}
