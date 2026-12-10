package com.example.HireFlow.repository;

import com.example.HireFlow.entity.User;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface UserRepo extends MongoRepository<User, ObjectId> {

    Optional<User>findByEmail(String email);
    boolean existsByEmail(String email);


}


