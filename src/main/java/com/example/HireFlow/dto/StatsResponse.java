package com.example.HireFlow.dto;

import java.util.Map;

public record StatsResponse(long total, Map<String, Long> byStatus, long upcomingInterviews) {
}
