package com.hospital.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.hospital.entity.User;
import com.hospital.repository.UserRepository;

@Component
public class AuthAccessHelper {

    private final UserRepository userRepository;

    public AuthAccessHelper(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null || "anonymousUser".equals(auth.getName())) {
            throw new AccessDeniedException("Authentication is required");
        }
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user not found"));
    }

    public void assertSelfOrRole(Long targetUserId, String... bypassRoles) {
        User current = getCurrentUser();
        String role = current.getRole() == null ? "" : current.getRole().trim().toUpperCase();
        for (String bypass : bypassRoles) {
            if (bypass.equalsIgnoreCase(role)) {
                return;
            }
        }
        if (targetUserId == null || !targetUserId.equals(current.getId())) {
            throw new AccessDeniedException("You are not authorized to access this resource");
        }
    }
}
