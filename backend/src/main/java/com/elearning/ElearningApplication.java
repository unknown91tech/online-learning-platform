package com.elearning;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Online Learning Platform backend.
 *
 * Layers (each layer only talks to the one below):
 *   web (REST controllers)  ->  service (business rules)  ->  repository / query (database)  ->  PostgreSQL
 */
@SpringBootApplication
public class ElearningApplication {

    public static void main(String[] args) {
        SpringApplication.run(ElearningApplication.class, args);
    }
}
