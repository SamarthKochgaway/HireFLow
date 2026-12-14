package com.example.HireFlow.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "job_application")
@CompoundIndex(def="{'userId' : 1,'status': 1}")
@Data
@NoArgsConstructor
public class JobApplication {
    @Id
    private ObjectId id;
    @NonNull
    private String companyName;
    @NonNull
    private String jobTitle;

    private String jobPostUrl;   // optional

    private LocalDate applicationDate = LocalDate.now();
    @Indexed
    private Status status;

    private LocalDateTime updatedAt;
    private LocalDateTime interviewDate;
    private String userId;

    private List<Note> notes = new ArrayList<>();

}

