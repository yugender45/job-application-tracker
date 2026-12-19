package com.jobtracker.dto;

import com.jobtracker.model.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ApplicationRequest(
        @NotBlank @Size(max = 100) String company,
        @NotBlank @Size(max = 100) String role,
        @Size(max = 100) String location,
        @Size(max = 500) @Pattern(regexp = "^https?://.+", message = "must start with http:// or https://") String jobUrl,
        @NotNull ApplicationStatus status,
        LocalDate appliedDate,
        @Size(max = 2000) String notes) {
}
