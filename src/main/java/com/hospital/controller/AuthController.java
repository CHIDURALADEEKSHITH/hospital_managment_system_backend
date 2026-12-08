package com.hospital.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.hospital.entity.User;
import com.hospital.security.JwtService;
import com.hospital.service.AuthService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        try {
            if (user.getRole() == null || user.getRole().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Role is required");
            }

            String role = user.getRole().trim().toUpperCase();
            User savedUser = "PATIENT".equals(role)
                    ? authService.registerPatient(user)
                    : registerStaffWithRole(user, role);

            return ResponseEntity.status(HttpStatus.CREATED).body(savedUser);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    private User registerStaffWithRole(User user, String role) {
        user.setRole(role);
        return authService.registerStaff(user);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> loginRequest) {
        try {
            String email = loginRequest.get("email");
            String mobile = loginRequest.get("mobile");
            String password = loginRequest.get("password");

            String loginValue;
            if (email != null && !email.trim().isEmpty()) {
                loginValue = email.trim();
            } else if (mobile != null && !mobile.trim().isEmpty()) {
                loginValue = mobile.trim();
            } else {
                return ResponseEntity.badRequest().body("Email or mobile is required");
            }

            if (password == null || password.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Password is required");
            }

            String token = authService.login(loginValue, password);
            User user = authService.findUserByLoginValue(loginValue);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Login successful");
            response.put("token", token);
            response.put("userId", user.getId());
            response.put("name", user.getFullName());
            response.put("role", user.getRole());
            response.put("uhid", user.getUhid());
            response.put("email", user.getEmail());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(e.getMessage());
        }
    }

    @PutMapping("/patient/profile")
    public ResponseEntity<?> updatePatientProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, String> request) {
        try {
            if (userDetails == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Please log in first"));
            }

            User updatedUser = authService.updatePatientProfile(
                    userDetails.getUsername(),
                    request.get("fullName"),
                    request.get("email"),
                    request.get("oldPassword"),
                    request.get("newPassword"),
                    request.get("confirmNewPassword")
            );

            String freshToken = jwtService.generateToken(
                    updatedUser.getEmail(),
                    updatedUser.getRole()
            );

            return ResponseEntity.ok(buildProfileResponse(updatedUser, freshToken));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/profile")
    public ResponseEntity<?> getMyProfile(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Please log in first"));
        }
        return ResponseEntity.ok(authService.getProfileByEmail(userDetails.getUsername()));
    }

    @PutMapping("/staff/profile")
    public ResponseEntity<?> updateStaffProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Map<String, Object> request) {
        try {
            if (userDetails == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Please log in first"));
            }

            User updatedUser = authService.updateStaffProfile(
                    userDetails.getUsername(),
                    request
            );

            String freshToken = jwtService.generateToken(
                    updatedUser.getEmail(),
                    updatedUser.getRole()
            );

            return ResponseEntity.ok(buildProfileResponse(updatedUser, freshToken));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    private Map<String, Object> buildProfileResponse(User updatedUser, String freshToken) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Profile updated successfully");
        response.put("token", freshToken);
        response.put("userId", updatedUser.getId());
        response.put("id", updatedUser.getId());
        response.put("name", updatedUser.getFullName());
        response.put("fullName", updatedUser.getFullName());
        response.put("email", updatedUser.getEmail());
        response.put("mobile", updatedUser.getMobile());
        response.put("uhid", updatedUser.getUhid());
        response.put("role", updatedUser.getRole());
        response.put("department", updatedUser.getDepartment());
        response.put("qualification", updatedUser.getQualification());
        response.put("specialization", updatedUser.getSpecialization());
        response.put("experience", updatedUser.getExperience());
        response.put("medicalRegistrationNumber", updatedUser.getMedicalRegistrationNumber());
        response.put("status", updatedUser.getStatus());
        return response;
    }
}
