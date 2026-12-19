package com.jobtracker.dto;

import com.jobtracker.model.ApplicationStatus;
import com.jobtracker.model.JobApplication;

import java.time.Instant;
import java.time.LocalDate;

public record ApplicationResponse(
        Long id,
        String company,
        String role,
        String location,
        String jobUrl,
        ApplicationStatus status,
        LocalDate appliedDate,
        String notes,
        Instant createdAt) {

    public static ApplicationResponse from(JobApplication a) {
        return new ApplicationResponse(a.getId(), a.getCompany(), a.getRole(), a.getLocation(),
                a.getJobUrl(), a.getStatus(), a.getAppliedDate(), a.getNotes(), a.getCreatedAt());
    }
}
