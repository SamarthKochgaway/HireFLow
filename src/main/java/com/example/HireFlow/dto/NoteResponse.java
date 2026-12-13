package com.example.HireFlow.dto;

import java.time.LocalDateTime;

public record NoteResponse(

        String content,
        String id,
        LocalDateTime createdAt
) {}
