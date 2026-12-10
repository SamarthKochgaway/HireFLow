package com.example.HireFlow.dto;

public record AuthResponse(String token, String userId, String name, String email) {}