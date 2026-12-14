package com.example.HireFlow.service;

import com.example.HireFlow.dto.*;
import com.example.HireFlow.entity.Note;
import com.example.HireFlow.exception.ApplicationNotFound;
import com.example.HireFlow.exception.DuplicateApplication;
import com.example.HireFlow.exception.InvalidStatusTransition;
import com.example.HireFlow.exception.NoteNotFound;
import com.example.HireFlow.repository.JobApplicationRepo;
import com.example.HireFlow.entity.JobApplication;
import com.example.HireFlow.entity.Status;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class JobApplicationService {

    @Autowired
    private JobApplicationRepo jobApplicationRepo;
    @Autowired
    private MongoTemplate mongoTemplate;

    public ApplicationResponse create(CreateApplicationRequest request){
        String userId = currentUserId();
        String companyName = request.getCompanyName().trim();
        String jobTitle = request.getJobTitle().trim();
        String jobPostUrl = (request.getJobPostUrl() == null || request.getJobPostUrl().isBlank())
                ? null : request.getJobPostUrl().trim();
        LocalDate appliedOn = request.getApplicationDate() != null ? request.getApplicationDate() : LocalDate.now();

        // An interview can't happen before you applied
        if (request.getInterviewDate() != null
                && request.getInterviewDate().toLocalDate().isBefore(appliedOn)) {
            throw new IllegalArgumentException("Interview date cannot be before the application date");
        }

        // Same user + same company + same job title (ignoring case) = duplicate
        if (isDuplicate(userId, companyName, jobTitle)) {
            throw new DuplicateApplication(companyName, jobTitle);
        }

        JobApplication application = new JobApplication();
        application.setJobTitle(jobTitle);
        application.setCompanyName(companyName);
        application.setJobPostUrl(jobPostUrl);
        application.setApplicationDate(appliedOn);
        application.setStatus(Status.APPLIED);
        application.setUpdatedAt(LocalDateTime.now());
        application.setInterviewDate(request.getInterviewDate());
        application.setUserId(userId);
        return toResponse(jobApplicationRepo.save(application));

    }

    private boolean isDuplicate(String userId, String companyName, String jobTitle) {
        // ^...$ = exact match, "i" = case-insensitive, Pattern.quote = treat user text literally
        Query query = new Query(Criteria.where("userId").is(userId)
                .and("companyName").regex("^" + Pattern.quote(companyName) + "$", "i")
                .and("jobTitle").regex("^" + Pattern.quote(jobTitle) + "$", "i"));
        return mongoTemplate.exists(query, JobApplication.class);
    }

    public Page<ApplicationResponse>getAllApplications(Status status, String keyword, int page, int size, String sortBy, String direction){
         Pageable pageable = buildPageable(page,size,sortBy,direction);

        Query query = new Query();
         List<Criteria> conditions = new ArrayList<>();
         conditions.add(Criteria.where("userId").is(currentUserId()));
         if(keyword!=null && !keyword.trim().isEmpty()){
             String safePattern = Pattern.quote(keyword.trim());

             conditions.add(new Criteria().orOperator(
                     Criteria.where("companyName").regex(safePattern,"i"),
                     Criteria.where("jobTitle").regex(safePattern,"i")
             ));
         }
        if(status!=null){
            conditions.add(Criteria.where("status").is(status));
        }
        if (!conditions.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(
                    conditions.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, JobApplication.class);
        query.with(pageable);
               List<JobApplication>results = mongoTemplate.find(query, JobApplication.class);

               List<ApplicationResponse>responses = results.stream().map(this::toResponse).toList();
          return new PageImpl<>(responses, pageable, total);

    }


    public Optional<ApplicationResponse> getById(ObjectId id) {
        return jobApplicationRepo.findByIdAndUserId(id,currentUserId()).map(this::toResponse);
    }

    private ApplicationResponse toResponse(JobApplication application) {
        ApplicationResponse response = new ApplicationResponse();
        response.setId(application.getId() != null ? application.getId().toHexString() : null);
        response.setCompanyName(application.getCompanyName());
        response.setJobTitle(application.getJobTitle());
        response.setJobPostUrl(application.getJobPostUrl());
        response.setApplicationDate(application.getApplicationDate());
        response.setStatus(application.getStatus());
        response.setUpdatedAt(application.getUpdatedAt());
        response.setInterviewDate(application.getInterviewDate());
        response.setAllowedNextStatuses(
                application.getStatus() != null ? application.getStatus().allowedNext() : List.of());
        List<NoteResponse> notes = application.getNotes() == null
                ? List.of()
                : application.getNotes().stream()
                .map(n -> new NoteResponse(n.getContent(), n.getId(), n.getCreatedAt()))
                .toList();
        response.setNotes(notes);
        return response;
    }
    public void deleteById(ObjectId id){
        JobApplication application = jobApplicationRepo.findByIdAndUserId(id, currentUserId())
                .orElseThrow(() -> new ApplicationNotFound("Application not found with id " + id));
        jobApplicationRepo.delete(application);
    }

    public ApplicationResponse updatedStatus(ObjectId id, Status newStatus){

     JobApplication application = jobApplicationRepo.findByIdAndUserId(id,currentUserId())
             .orElseThrow(()-> new ApplicationNotFound("Application not found with id " + id));

     Status current = application.getStatus();
     if(!current.canMoveto(newStatus)) {
       throw new InvalidStatusTransition(current, newStatus);
     }
     application.setStatus(newStatus);
     application.setUpdatedAt(LocalDateTime.now());

     return toResponse(jobApplicationRepo.save(application));

    }

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("applicationDate", "updatedAt");

    private Pageable buildPageable(int page, int size, String sortBy, String direction) {
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Invalid sortBy: " + sortBy + ". Allowed: " + ALLOWED_SORT_FIELDS);
        }

        Sort.Direction dir;
        try {
            dir = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid direction: " + direction + ". Use asc or desc");
        }

        return PageRequest.of(page, size, Sort.by(dir, sortBy));
    }

    private String currentUserId(){
        return SecurityContextHolder.getContext().getAuthentication().getName();

    }

    public ApplicationResponse addNote(ObjectId applicationId, CreateNoteRequest request) {
        JobApplication application = jobApplicationRepo.findByIdAndUserId(applicationId, currentUserId())
                .orElseThrow(() -> new ApplicationNotFound("Application not found with id " + applicationId));

        Note note = new Note();
        note.setId(UUID.randomUUID().toString());
        note.setContent(request.content().trim());
        note.setCreatedAt(LocalDateTime.now());

        if (application.getNotes() == null) {
            application.setNotes(new ArrayList<>());
        }
        application.getNotes().add(note);
        application.setUpdatedAt(LocalDateTime.now());

        return toResponse(jobApplicationRepo.save(application));
    }

    public void deleteNote(ObjectId applicationId, String noteId) {
        JobApplication application = jobApplicationRepo.findByIdAndUserId(applicationId, currentUserId())
                .orElseThrow(() -> new ApplicationNotFound("Application not found with id " + applicationId));

        boolean removed = application.getNotes() != null
                && application.getNotes().removeIf(n -> n.getId().equals(noteId));

        if (!removed) {
            throw new NoteNotFound("Note not found with id " + noteId);
        }
        application.setUpdatedAt(LocalDateTime.now());
        jobApplicationRepo.save(application);
    }

    public StatsResponse getStats() {
        String userId = currentUserId();

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("userId").is(userId)),
                Aggregation.group("status").count().as("count")
        );
        List<StatusCount> counts = mongoTemplate
                .aggregate(aggregation, JobApplication.class, StatusCount.class)
                .getMappedResults();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Status s : Status.values()) {
            byStatus.put(s.name(), 0L);
        }
        for (StatusCount c : counts) {
            byStatus.put(c.id(), c.count());
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();

        LocalDateTime now = LocalDateTime.now();
        Query upcoming = new Query(Criteria.where("userId").is(userId)
                .and("interviewDate").gte(now).lte(now.plusDays(7)));
        long upcomingInterviews = mongoTemplate.count(upcoming, JobApplication.class);

        return new StatsResponse(total, byStatus, upcomingInterviews);
    }

}
