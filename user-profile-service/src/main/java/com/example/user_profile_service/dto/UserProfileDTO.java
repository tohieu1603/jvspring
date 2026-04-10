package com.example.user_profile_service.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder
public class UserProfileDTO {
    private Long id;
    private Long userId;
    private String firstName;
    private String lastName;
    private String phone;
    private LocalDate birthDate;
    private String gender;
    private String avatarUrl;
    private String bio;
    private Instant createdAt;
    private Instant updatedAt;
}
