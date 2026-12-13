package com.example.HireFlow.dto;

import com.example.HireFlow.entity.Status;
import lombok.Data;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class ApplicationResponse {
    private ObjectId id;
    private String companyName;
    private String jobTitle;
    private String jobPostUrl;
    private LocalDate applicationDate = LocalDate.now();
    private Status status;
    private LocalDateTime updatedAt;
    private LocalDateTime interviewDate;
    private List<NoteResponse>notes;
}
