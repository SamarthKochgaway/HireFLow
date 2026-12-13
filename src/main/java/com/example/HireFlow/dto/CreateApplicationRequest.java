package com.example.HireFlow.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NonNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class CreateApplicationRequest {

    @NotBlank(message = "Company name cannot be blank")
    private String companyName;
    @NotBlank(message = "Job Title name cannot be blank")
    private String jobTitle;
    @NotBlank(message = "Job post URL cannot be blank")
    private String jobPostUrl;
    private LocalDate applicationDate = LocalDate.now();
    private LocalDateTime interviewDate;
}
