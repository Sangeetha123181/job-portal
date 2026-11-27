package com.careerspring.portal.dto;

import com.careerspring.portal.model.ApplicationStatus;
import com.careerspring.portal.model.EmploymentType;
import com.careerspring.portal.model.Role;
import com.careerspring.portal.model.WorkMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 10, max = 72) String password,
            @NotNull Role role,
            @Size(max = 120) String companyName) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password) {
    }

    public record UserResponse(Long id, String fullName, String email, Role role, String companyName) {
    }

    public record AuthResponse(String token, UserResponse user) {
    }

    public record JobRequest(
            @NotBlank @Size(max = 140) String title,
            @NotBlank @Size(max = 10000) String description,
            @NotBlank @Size(max = 120) String location,
            @NotNull EmploymentType employmentType,
            @NotNull WorkMode workMode,
            @NotBlank @Size(max = 60) String category,
            @DecimalMin("0.0") BigDecimal minSalary,
            @DecimalMin("0.0") BigDecimal maxSalary) {
    }

    public record JobResponse(
            Long id,
            String title,
            String description,
            String companyName,
            String location,
            EmploymentType employmentType,
            WorkMode workMode,
            String category,
            BigDecimal minSalary,
            BigDecimal maxSalary,
            String status,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record ApplicationResponse(
            Long id,
            Long jobId,
            String jobTitle,
            String companyName,
            Long candidateId,
            String candidateName,
            String candidateEmail,
            String coverLetter,
            ApplicationStatus status,
            Instant appliedAt) {
    }

    public record StatusRequest(@NotNull ApplicationStatus status) {
    }

    public record ApiError(Instant timestamp, int status, String error, String message) {
    }
}
