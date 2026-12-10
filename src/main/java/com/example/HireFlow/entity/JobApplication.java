package com.example.HireFlow.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Document(collection = "job_application")
@Data
@NoArgsConstructor
public class JobApplication {
    @Id
    private ObjectId id;
    @NonNull
    private String companyName;
    @NonNull
    private String jobTitle;
    @NonNull
    private String userName;
    @NonNull
    private String jobPostUrl;

    private LocalDate applicationDate = LocalDate.now();
    @Indexed
    private Status status;

    private LocalDateTime updatedAt;
    private LocalDateTime interviewDate;


}

