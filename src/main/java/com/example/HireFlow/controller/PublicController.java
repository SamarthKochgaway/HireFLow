package com.example.HireFlow.controller;

import com.example.HireFlow.dto.*;
import com.example.HireFlow.entity.JobApplication;
import com.example.HireFlow.entity.Note;
import com.example.HireFlow.entity.Status;
import com.example.HireFlow.exception.ApplicationNotFound;
import com.example.HireFlow.service.JobApplicationService;
import jakarta.validation.Valid;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/applications")

public class PublicController {
    @Autowired
    private JobApplicationService jobApplicationService;

    @GetMapping
    public ResponseEntity<Page<ApplicationResponse>> getAllApplications(
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "applicationDate") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return ResponseEntity.ok(jobApplicationService.getAllApplications(status, keyword, page, size, sortBy, direction));


    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> createNewApplication(@Valid @RequestBody CreateApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobApplicationService.create(request));
    }

    @GetMapping("/id/{myId}")
    public ResponseEntity<ApplicationResponse> getById(@PathVariable ObjectId myId) {
        return jobApplicationService.getById(myId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ApplicationNotFound("Application not found with id " + myId));
    }

    @DeleteMapping("id/{myId}")
    public ResponseEntity<?> deletebyId(@PathVariable ObjectId myId) {
        jobApplicationService.deleteById(myId);
        return ResponseEntity.noContent().build();

    }

    @PatchMapping("id/{myId}/status")
    public ResponseEntity<ApplicationResponse> updateStatus(@PathVariable ObjectId myId, @Valid @RequestBody UpdateStatusRequest request) {

        ApplicationResponse updated = jobApplicationService.updatedStatus(myId, request.getStatus());
        return ResponseEntity.ok(updated);
    }


    @PostMapping("id/{myId}/notes")
    public ResponseEntity<ApplicationResponse> createNewNote(@PathVariable ObjectId myId, @Valid @RequestBody CreateNoteRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(jobApplicationService.addNote(myId, request));
    }

    @DeleteMapping("/id/{myId}/notes/{noteId}")
    public ResponseEntity<Void> deleteNote(@PathVariable ObjectId myId, @PathVariable String noteId) {
        jobApplicationService.deleteNote(myId, noteId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<StatsResponse> getStats() {
        return ResponseEntity.ok(jobApplicationService.getStats());
    }

}
