package com.example.HireFlow.controller;

import com.example.HireFlow.dto.ApplicationResponse;
import com.example.HireFlow.dto.CreateApplicationRequest;
import com.example.HireFlow.dto.UpdateStatusRequest;
import com.example.HireFlow.entity.JobApplication;
import com.example.HireFlow.entity.Status;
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
            @RequestParam(defaultValue = "desc") String direction){

     return ResponseEntity.ok(jobApplicationService.getAllApplications(status,keyword, page, size, sortBy, direction));


}
@PostMapping
    public ApplicationResponse createNewApplication(@Valid @RequestBody CreateApplicationRequest request){
    return jobApplicationService.create(request);
}

@GetMapping("id/{myId}")

    public ResponseEntity<?> getById(@PathVariable ObjectId myId){

    Optional<ApplicationResponse> byId = jobApplicationService.getById(myId);

    if(byId.isPresent()){
        return new ResponseEntity<>(byId.get(),HttpStatus.OK);
    }
    else {
        return new ResponseEntity<>(byId.get(),HttpStatus.NOT_FOUND);
    }
}
@DeleteMapping("id/{myId}")
public ResponseEntity<?> deletebyId(@PathVariable ObjectId myId) {
    if (jobApplicationService.deleteById(myId)) {
        return ResponseEntity.noContent().build();
    } else {
        return ResponseEntity.notFound().build();
    }

}

@PatchMapping("id/{myId}/status")
    public ResponseEntity<ApplicationResponse>updateStatus(@PathVariable ObjectId myId,@Valid @RequestBody UpdateStatusRequest request ){

        ApplicationResponse updated = jobApplicationService.updatedStatus(myId, request.getStatus());
        return ResponseEntity.ok(updated);


    }


}
