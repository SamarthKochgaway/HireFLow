package com.example.HireFlow.entity;

import lombok.Data;
import lombok.NonNull;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document("users")
@Data
public class User {

@Id
private ObjectId id;

@Indexed(unique = true)
@NonNull
private String email;
@NonNull
private String name;
@NonNull
private String password;
private LocalDateTime createdAt;
public User(){}


}
