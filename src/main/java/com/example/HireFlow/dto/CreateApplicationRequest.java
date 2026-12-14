package com.example.HireFlow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class CreateApplicationRequest {

    @NotBlank(message = "Company name cannot be blank")
    @Size(max = 100, message = "Company name must be at most 100 characters")
    private String companyName;

    @NotBlank(message = "Job title cannot be blank")
    @Size(max = 100, message = "Job title must be at most 100 characters")
    private String jobTitle;

    // Optional: lets the user reopen the job description later
    @Size(max = 2048, message = "Job post URL is too long")
    @Pattern(regexp = "^$|^https?://\\S+$", message = "Job post URL must start with http:// or https://")
    private String jobPostUrl;

    @PastOrPresent(message = "Application date cannot be in the future")
    private LocalDate applicationDate = LocalDate.now();

    private LocalDateTime interviewDate;
}
