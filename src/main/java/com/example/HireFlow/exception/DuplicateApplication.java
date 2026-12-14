package com.example.HireFlow.exception;

public class DuplicateApplication extends RuntimeException {
    public DuplicateApplication(String companyName, String jobTitle) {
        super("You already have an application for " + jobTitle + " at " + companyName);
    }
}
