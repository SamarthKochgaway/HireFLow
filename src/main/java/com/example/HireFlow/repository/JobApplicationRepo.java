package com.example.HireFlow.repository;

import com.example.HireFlow.entity.JobApplication;
import com.example.HireFlow.entity.Status;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface JobApplicationRepo extends MongoRepository<JobApplication,ObjectId>{

    List<JobApplication> findByStatus(Status status) ;
    List<JobApplication> findByCompanyNameContainingIgnoreCaseOrJobTitleContainingIgnoreCase(String companyName, String jobTitle);


}//ObjectId because we have mapped @Id to objectId
