package com.example.HireFlow.service;

import com.example.HireFlow.dto.AuthResponse;
import com.example.HireFlow.dto.LoginRequest;
import com.example.HireFlow.dto.RegisterRequest;
import com.example.HireFlow.entity.User;
import com.example.HireFlow.exception.EmailAlreadyExistsException;
import com.example.HireFlow.exception.InvalidCredentialsException;
import com.example.HireFlow.repository.UserRepo;
import com.example.HireFlow.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UserRepo userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepo userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }
        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setCreatedAt(LocalDateTime.now());
        User saved = userRepository.save(user);
        return buildResponse(saved);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }
        return buildResponse(user);
    }

    private AuthResponse buildResponse(User user) {
        String userId = user.getId().toHexString();
        String token = jwtService.generateToken(userId, user.getEmail());
        return new AuthResponse(token, userId, user.getName(), user.getEmail());
    }
}