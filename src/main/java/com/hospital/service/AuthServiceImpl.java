package com.hospital.service;

import java.util.List;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.hospital.entity.User;
import com.hospital.repository.UserRepository;
import com.hospital.security.JwtService;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public synchronized User registerPatient(User user) {
        validateBasicRegistration(user);

        if (userRepository.findByEmail(user.getEmail().trim()).isPresent()) {
            throw new RuntimeException("Email already registered");
        }

        if (userRepository.findByMobile(user.getMobile().trim()).isPresent()) {
            throw new RuntimeException("Mobile number already registered");
        }

        user.setFullName(user.getFullName().trim());
        user.setEmail(user.getEmail().trim().toLowerCase());
        user.setMobile(user.getMobile().trim());
        user.setRole("PATIENT");
        user.setId(generateUserId("PATIENT"));
        user.setUhid(generateUhid());
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus("ACTIVE");

        return userRepository.save(user);
    }

    @Override
    public synchronized User registerStaff(User user) {
        validateBasicRegistration(user);

        if (userRepository.findByEmail(user.getEmail().trim()).isPresent()) {
            throw new RuntimeException("Email already registered");
        }

        if (userRepository.findByMobile(user.getMobile().trim()).isPresent()) {
            throw new RuntimeException("Mobile number already registered");
        }

        String role = user.getRole();
        if (role == null || role.trim().isEmpty()) {
            throw new RuntimeException("Staff role is required");
        }
        role = role.trim().toUpperCase();

        if (!isValidStaffRole(role)) {
            throw new RuntimeException("Invalid staff role");
        }

        if ("DOCTOR".equals(role) && (user.getSpecialization() == null || user.getSpecialization().isBlank())) {
            throw new RuntimeException("Specialization is required for doctors");
        }

        user.setFullName(user.getFullName().trim());
        user.setEmail(user.getEmail().trim().toLowerCase());
        user.setMobile(user.getMobile().trim());
        user.setRole(role);
        user.setId(generateUserId(role));
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus("PENDING");

        return userRepository.save(user);
    }

    @Override
    public String login(String emailOrMobile, String password) {
        User user = findUserByLoginValue(emailOrMobile);

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("Invalid email/mobile or password");
        }

        String status = user.getStatus();
        if (status == null) {
            throw new RuntimeException("User status is not available");
        }
        if ("PENDING".equalsIgnoreCase(status)) {
            throw new RuntimeException("Your account is waiting for admin approval");
        }
        if ("REJECTED".equalsIgnoreCase(status)) {
            throw new RuntimeException("Your staff registration has been rejected");
        }
        if ("INACTIVE".equalsIgnoreCase(status)) {
            throw new RuntimeException("Your account is inactive");
        }

        return jwtService.generateToken(user.getEmail(), user.getRole());
    }

    @Override
    public User findUserByLoginValue(String loginValue) {
        if (loginValue == null || loginValue.trim().isEmpty()) {
            throw new RuntimeException("Email or mobile is required");
        }

        String trimmed = loginValue.trim();

        if (trimmed.contains("@")) {
            return userRepository.findByEmail(trimmed.toLowerCase())
                    .or(() -> userRepository.findByEmail(trimmed))
                    .orElseThrow(() -> new RuntimeException("Invalid email or password"));
        }

        return userRepository.findByMobile(trimmed)
                .orElseThrow(() -> new RuntimeException("Invalid mobile or password"));
    }

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    private void validateBasicRegistration(User user) {
        if (user.getFullName() == null || user.getFullName().trim().isEmpty()) {
            throw new RuntimeException("Full name is required");
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()
                || !user.getEmail().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new RuntimeException("Enter a valid email address");
        }
        if (user.getMobile() == null || user.getMobile().trim().isEmpty()) {
            throw new RuntimeException("Mobile number is required");
        }
        if (user.getPassword() == null || user.getPassword().length() < 6) {
            throw new RuntimeException("Password must contain at least 6 characters");
        }
    }

    private Long generateUserId(String role) {
        long startId;
        switch (role.toUpperCase()) {
            case "PATIENT": startId = 10001; break;
            case "ADMIN": startId = 20001; break;
            case "DOCTOR": startId = 30001; break;
            case "NURSE": startId = 40001; break;
            case "RECEPTIONIST": startId = 50001; break;
            case "PHARMACIST": startId = 60001; break;
            case "LAB_INCHARGE": startId = 70001; break;
            case "BED_INCHARGE": startId = 80001; break;
            default: throw new RuntimeException("Invalid staff role");
        }

        Long maxId = userRepository
                .findByRole(role)
                .stream()
                .map(User::getId)
                .max(Long::compareTo)
                .orElse(startId - 1);

        return maxId + 1;
    }

    private boolean isValidStaffRole(String role) {
        return role.equals("DOCTOR")
                || role.equals("NURSE")
                || role.equals("RECEPTIONIST")
                || role.equals("PHARMACIST")
                || role.equals("LAB_INCHARGE")
                || role.equals("BED_INCHARGE");
    }

    private String generateUhid() {
        long number = 10001;
        List<User> patients = userRepository.findByRole("PATIENT");
        if (!patients.isEmpty()) {
            number = patients.stream()
                    .map(User::getUhid)
                    .filter(uhid -> uhid != null && uhid.startsWith("UHID"))
                    .map(uhid -> {
                        try {
                            return Long.parseLong(uhid.substring(4));
                        } catch (Exception e) {
                            return 10000L;
                        }
                    })
                    .filter(n -> n < 1_000_000_000L)
                    .max(Long::compareTo)
                    .orElse(10000L) + 1;
        }
        return "UHID" + number;
    }

    @Override
    public synchronized User registerWalkInPatient(User user) {
        if (user.getFullName() == null || user.getFullName().trim().isEmpty()) {
            throw new RuntimeException("Full name is required");
        }
        if (user.getMobile() == null || user.getMobile().trim().isEmpty()) {
            throw new RuntimeException("Mobile number is required");
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()
                || !user.getEmail().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new RuntimeException("Valid email address is required");
        }

        String normalizedEmail = user.getEmail().trim().toLowerCase();
        String trimmedMobile = user.getMobile().trim();

        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw new RuntimeException("Email already registered");
        }
        if (userRepository.findByMobile(trimmedMobile).isPresent()) {
            throw new RuntimeException("Mobile number already registered");
        }

        user.setFullName(user.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setMobile(trimmedMobile);
        user.setRole("PATIENT");
        user.setId(generateUserId("PATIENT"));
        user.setUhid(generateUhid());
        user.setPassword(passwordEncoder.encode(trimmedMobile));
        user.setStatus("ACTIVE");

        return userRepository.save(user);
    }

    @Override
    public User updatePatientProfile(
            String loggedInEmail,
            String fullName,
            String email,
            String oldPassword,
            String newPassword,
            String confirmNewPassword) {

        User patient = userRepository.findByEmail(loggedInEmail)
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        if (!"PATIENT".equalsIgnoreCase(patient.getRole())) {
            throw new RuntimeException("Only patients can update this profile");
        }

        if (fullName == null || fullName.trim().isEmpty()) {
            throw new RuntimeException("Full name is required");
        }

        if (email == null || email.trim().isEmpty()
                || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new RuntimeException("Enter a valid email address");
        }

        String updatedEmail = email.trim().toLowerCase();

        userRepository.findByEmail(updatedEmail)
                .ifPresent(existingUser -> {
                    if (!existingUser.getId().equals(patient.getId())) {
                        throw new RuntimeException("Email is already registered");
                    }
                });

        applyPasswordChangeIfRequested(patient, oldPassword, newPassword, confirmNewPassword);

        patient.setFullName(fullName.trim());
        patient.setEmail(updatedEmail);

        return userRepository.save(patient);
    }

    @Override
    public User getProfileByEmail(String loggedInEmail) {
        return userRepository.findByEmail(loggedInEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Override
    public User updateStaffProfile(String loggedInEmail, Map<String, Object> payload) {
        User staff = userRepository.findByEmail(loggedInEmail)
                .orElseThrow(() -> new RuntimeException("Staff member not found"));

        if ("PATIENT".equalsIgnoreCase(staff.getRole())) {
            throw new RuntimeException("Patients must use the patient profile endpoint");
        }

        String fullName = str(payload.get("fullName"));
        String email = str(payload.get("email"));
        String mobile = str(payload.get("mobile"));

        if (fullName == null) {
            throw new RuntimeException("Full name is required");
        }
        if (email == null || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new RuntimeException("Enter a valid email address");
        }
        if (mobile == null) {
            throw new RuntimeException("Mobile number is required");
        }

        String normalizedEmail = email.toLowerCase();
        userRepository.findByEmail(normalizedEmail)
                .ifPresent(existing -> {
                    if (!existing.getId().equals(staff.getId())) {
                        throw new RuntimeException("Email is already registered");
                    }
                });

        userRepository.findByMobile(mobile)
                .ifPresent(existing -> {
                    if (!existing.getId().equals(staff.getId())) {
                        throw new RuntimeException("Mobile number is already registered");
                    }
                });

        applyPasswordChangeIfRequested(
                staff,
                payload.get("oldPassword") != null ? String.valueOf(payload.get("oldPassword")) : null,
                payload.get("newPassword") != null ? String.valueOf(payload.get("newPassword")) : null,
                payload.get("confirmNewPassword") != null ? String.valueOf(payload.get("confirmNewPassword")) : null
        );

        staff.setFullName(fullName);
        staff.setEmail(normalizedEmail);
        staff.setMobile(mobile);

        if (payload.containsKey("department")) {
            staff.setDepartment(str(payload.get("department")));
        }

        if ("DOCTOR".equalsIgnoreCase(staff.getRole())) {
            if (payload.containsKey("qualification")) {
                staff.setQualification(str(payload.get("qualification")));
            }
            if (payload.containsKey("specialization")) {
                staff.setSpecialization(str(payload.get("specialization")));
            }
            if (payload.containsKey("medicalRegistrationNumber")) {
                staff.setMedicalRegistrationNumber(str(payload.get("medicalRegistrationNumber")));
            }
            if (payload.containsKey("experience")) {
                String exp = str(payload.get("experience"));
                if (exp == null) {
                    staff.setExperience(null);
                } else {
                    int years = Integer.parseInt(exp);
                    if (years < 0) {
                        throw new RuntimeException("Experience cannot be negative");
                    }
                    staff.setExperience(years);
                }
            }
        }

        return userRepository.save(staff);
    }

    private void applyPasswordChangeIfRequested(
            User user,
            String oldPassword,
            String newPassword,
            String confirmNewPassword) {

        boolean changingPassword =
                (oldPassword != null && !oldPassword.isEmpty())
                || (newPassword != null && !newPassword.isEmpty())
                || (confirmNewPassword != null && !confirmNewPassword.isEmpty());

        if (!changingPassword) {
            return;
        }
        if (oldPassword == null || oldPassword.isEmpty()
                || !passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Old password is incorrect");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new RuntimeException("New password must contain at least 8 characters");
        }
        if (newPassword.equals(oldPassword)) {
            throw new RuntimeException("New password must differ from the old password");
        }
        if (confirmNewPassword == null || !newPassword.equals(confirmNewPassword)) {
            throw new RuntimeException("New password and confirmation do not match");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
    }

    private String str(Object value) {
        if (value == null) return null;
        String trimmed = String.valueOf(value).trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
