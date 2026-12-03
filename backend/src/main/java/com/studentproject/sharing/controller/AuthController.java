package com.studentproject.sharing.controller;

import com.studentproject.sharing.payload.AuthResponse;
import com.studentproject.sharing.payload.LoginRequest;
import com.studentproject.sharing.payload.ProjectResponse;
import com.studentproject.sharing.payload.MessageResponse;
import com.studentproject.sharing.payload.RegisterRequest;
import com.studentproject.sharing.service.AuthService;
import com.studentproject.sharing.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired
    private AuthService authService;

    @Autowired
    private RecommendationService recommendationService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        AuthResponse response = authService.getCurrentUser(authentication);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    public ResponseEntity<MessageResponse> updateProfile(
            Authentication authentication,
            @RequestBody Map<String, String> body) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        authService.updateProfile(authentication,
                body.get("skills"),
                body.get("interests"));
        return ResponseEntity.ok(new MessageResponse("Profile updated successfully"));
    }

    @GetMapping("/recommendations")
    public ResponseEntity<List<ProjectResponse>> getRecommendations(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }
        List<ProjectResponse> results = recommendationService.getRecommendations(authentication);
        return ResponseEntity.ok(results);
    }
}
