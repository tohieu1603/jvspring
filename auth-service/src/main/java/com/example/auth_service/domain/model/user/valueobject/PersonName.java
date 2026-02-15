package com.example.auth_service.domain.model.user.valueobject;

import lombok.Value;

/**
 * Value Object representing Person's Full Name
 * Encapsulates first name and last name together
 */
@Value
public class PersonName {

    String firstName;
    String lastName;

    private PersonName(String firstName, String lastName) {
        if (firstName == null || firstName.trim().isEmpty()) {
            throw new IllegalArgumentException("First name cannot be null or empty");
        }
        if (lastName == null || lastName.trim().isEmpty()) {
            throw new IllegalArgumentException("Last name cannot be null or empty");
        }

        this.firstName = firstName.trim();
        this.lastName = lastName.trim();
    }

    public static PersonName of(String firstName, String lastName) {
        return new PersonName(firstName, lastName);
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    @Override
    public String toString() {
        return getFullName();
    }
}
