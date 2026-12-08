package com.hospital.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.hospital.entity.Appointment;
import com.hospital.entity.HospitalBill;
import com.hospital.entity.PharmacyBill;
import com.hospital.entity.User;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.HospitalBillRepository;
import com.hospital.repository.PharmacyBillRepository;
import com.hospital.repository.UserRepository;

@Service
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final HospitalBillRepository hospitalBillRepository;
    private final PharmacyBillRepository pharmacyBillRepository;

    public AdminServiceImpl(
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            HospitalBillRepository hospitalBillRepository,
            PharmacyBillRepository pharmacyBillRepository) {

        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.hospitalBillRepository = hospitalBillRepository;
        this.pharmacyBillRepository = pharmacyBillRepository;
    }

    // =========================================
    // VIEW ALL STAFF
    // =========================================

    @Override
    public List<User> getAllStaff() {

        List<User> staff = new ArrayList<>();

        staff.addAll(userRepository.findByRole("DOCTOR"));
        staff.addAll(userRepository.findByRole("NURSE"));
        staff.addAll(userRepository.findByRole("RECEPTIONIST"));
        staff.addAll(userRepository.findByRole("PHARMACIST"));
        staff.addAll(userRepository.findByRole("LAB_INCHARGE"));
        staff.addAll(userRepository.findByRole("BED_INCHARGE"));

        return staff;
    }

    // =========================================
    // VIEW PENDING STAFF
    // =========================================

    @Override
    public List<User> getPendingStaff() {
        return userRepository.findByStatus("PENDING");
    }

    // =========================================
    // APPROVE STAFF
    // =========================================

    @Override
    public User approveStaff(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("Staff not found"));

        user.setStatus("APPROVED");

        return userRepository.save(user);
    }

    // =========================================
    // REJECT STAFF
    // =========================================

    @Override
    public User rejectStaff(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("Staff not found"));

        user.setStatus("REJECTED");

        return userRepository.save(user);
    }

    // =========================================
    // ACTIVATE STAFF
    // =========================================

    @Override
    public User activateStaff(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("Staff not found"));

        user.setStatus("ACTIVE");

        return userRepository.save(user);
    }

    // =========================================
    // DEACTIVATE STAFF
    // =========================================

    @Override
    public User deactivateStaff(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("Staff not found"));

        user.setStatus("INACTIVE");

        return userRepository.save(user);
    }

    // =========================================
    // VIEW ALL PATIENTS
    // =========================================

    @Override
    public List<User> getAllPatients() {
        return userRepository.findByRole("PATIENT");
    }

    // =========================================
    // VIEW ALL DOCTORS
    // =========================================

    @Override
    public List<User> getAllDoctors() {
        return userRepository.findByRole("DOCTOR");
    }

    // =========================================
    // VIEW ALL NURSES
    // =========================================

    @Override
    public List<User> getAllNurses() {
        return userRepository.findByRole("NURSE");
    }

    // =========================================
    // VIEW ALL RECEPTIONISTS
    // =========================================

    @Override
    public List<User> getAllReceptionists() {
        return userRepository.findByRole("RECEPTIONIST");
    }

    // =========================================
    // VIEW ALL PHARMACISTS
    // =========================================

    @Override
    public List<User> getAllPharmacists() {
        return userRepository.findByRole("PHARMACIST");
    }

    // =========================================
    // VIEW ALL LAB IN-CHARGES
    // =========================================

    @Override
    public List<User> getAllLabIncharges() {
        return userRepository.findByRole("LAB_INCHARGE");
    }

    // =========================================
    // VIEW ALL BED IN-CHARGES
    // =========================================

    @Override
    public List<User> getAllBedIncharges() {
        return userRepository.findByRole("BED_INCHARGE");
    }

    @Override
    public User updateStaff(Long userId, User payload) {
        User existing = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Staff member not found"));

        if ("PATIENT".equalsIgnoreCase(existing.getRole())) {
            throw new RuntimeException("Patient accounts cannot be edited from staff management");
        }
        if (payload == null) {
            throw new RuntimeException("Staff details are required");
        }

        String fullName = payload.getFullName() != null ? payload.getFullName().trim() : "";
        String email = payload.getEmail() != null ? payload.getEmail().trim().toLowerCase() : "";
        String mobile = payload.getMobile() != null ? payload.getMobile().trim() : "";

        if (fullName.isEmpty()) {
            throw new RuntimeException("Full name is required");
        }
        if (email.isEmpty() || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new RuntimeException("Valid email address is required");
        }
        if (mobile.isEmpty()) {
            throw new RuntimeException("Mobile number is required");
        }

        userRepository.findByEmail(email)
                .ifPresent(found -> {
                    if (!found.getId().equals(existing.getId())) {
                        throw new RuntimeException("Email is already registered");
                    }
                });

        userRepository.findByMobile(mobile)
                .ifPresent(found -> {
                    if (!found.getId().equals(existing.getId())) {
                        throw new RuntimeException("Mobile number is already registered");
                    }
                });

        existing.setFullName(fullName);
        existing.setEmail(email);
        existing.setMobile(mobile);
        existing.setDepartment(trimOrNull(payload.getDepartment()));
        existing.setQualification(trimOrNull(payload.getQualification()));
        existing.setSpecialization(trimOrNull(payload.getSpecialization()));
        existing.setMedicalRegistrationNumber(trimOrNull(payload.getMedicalRegistrationNumber()));
        if (payload.getExperience() != null && payload.getExperience() < 0) {
            throw new RuntimeException("Experience cannot be negative");
        }
        existing.setExperience(payload.getExperience());

        if (payload.getRole() != null && !payload.getRole().trim().isEmpty()) {
            String nextRole = payload.getRole().trim().toUpperCase();
            if ("PATIENT".equals(nextRole) || "ADMIN".equals(nextRole)) {
                throw new RuntimeException("Invalid staff role change");
            }
            if (!"ADMIN".equalsIgnoreCase(existing.getRole())) {
                existing.setRole(nextRole);
            }
        }

        return userRepository.save(existing);
    }

    private String trimOrNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }

    // =========================================
    // DELETE STAFF
    // =========================================

    @Override
    public void deleteStaff(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Staff not found"));

        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new RuntimeException("Admin cannot be deleted");
        }

        try {
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new RuntimeException(
                    "Cannot delete staff member with existing clinical or billing records. Deactivate the account instead.");
        }
    }

    // =========================================
    // VIEW ALL APPOINTMENTS
    // =========================================

    @Override
    public List<Appointment> getAllAppointments() {

        return appointmentRepository.findAll();
    }

    // =========================================
    // VIEW ALL BILLING
    // =========================================

    @Override
    public List<HospitalBill> getAllBilling() {

        return hospitalBillRepository.findAll();
    }

    @Override
    public List<PharmacyBill> getAllPharmacyBilling() {
        return pharmacyBillRepository.findAll();
    }
}