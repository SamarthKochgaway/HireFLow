package com.example.HireFlow.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Note {

    private String id;
    private String content;
    private LocalDateTime createdAt;

}
