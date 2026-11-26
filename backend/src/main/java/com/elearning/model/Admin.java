package com.elearning.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ADMIN")
public class Admin extends User {

    protected Admin() {
    }

    public Admin(String firstName, String lastName, String email) {
        super(firstName, lastName, email);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }
}
