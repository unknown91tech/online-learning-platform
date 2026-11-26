package com.elearning.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("INSTRUCTOR")
public class Instructor extends User {

    @Column(length = 100)
    private String department;

    protected Instructor() {
    }

    public Instructor(String firstName, String lastName, String email, String department) {
        super(firstName, lastName, email);
        this.department = department;
    }

    @Override
    public Role getRole() {
        return Role.INSTRUCTOR;
    }

    public String getDepartment() {
        return department;
    }
}
