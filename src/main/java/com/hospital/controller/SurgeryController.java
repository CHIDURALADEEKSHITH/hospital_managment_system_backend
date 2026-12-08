package com.hospital.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hospital.entity.Surgery;
import com.hospital.security.AuthAccessHelper;
import com.hospital.service.SurgeryService;

@RestController
public class SurgeryController {

    private final SurgeryService surgeryService;
    private final AuthAccessHelper authAccessHelper;

    public SurgeryController(
            SurgeryService surgeryService,
            AuthAccessHelper authAccessHelper) {
        this.surgeryService = surgeryService;
        this.authAccessHelper = authAccessHelper;
    }

    @GetMapping("/admin/surgeries")
    public ResponseEntity<List<Surgery>> getAdminSurgeries() {
        return ResponseEntity.ok(surgeryService.getAllSurgeries());
    }

    @GetMapping("/receptionist/surgeries")
    public ResponseEntity<List<Surgery>> getReceptionistSurgeries() {
        return ResponseEntity.ok(surgeryService.getAllSurgeries());
    }

    @PutMapping("/receptionist/surgery/{surgeryId}/schedule")
    public ResponseEntity<Surgery> scheduleSurgery(
            @PathVariable Long surgeryId,
            @RequestBody Map<String, Object> payload) {
        return ResponseEntity.ok(surgeryService.scheduleSurgery(surgeryId, payload));
    }

    @GetMapping("/nurse/surgeries")
    public ResponseEntity<List<Surgery>> getNurseSurgeries() {
        return ResponseEntity.ok(surgeryService.getAllSurgeries());
    }

    @GetMapping("/doctor/{doctorId}/surgeries")
    public ResponseEntity<List<Surgery>> getDoctorSurgeries(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(surgeryService.getDoctorSurgeries(doctorId));
    }

    @GetMapping("/doctor/patient/{patientId}/surgeries")
    public ResponseEntity<List<Surgery>> getDoctorPatientSurgeries(@PathVariable Long patientId) {
        return ResponseEntity.ok(surgeryService.getPatientSurgeries(patientId));
    }

    @PostMapping("/doctor/surgery")
    public ResponseEntity<Surgery> createSurgery(@RequestBody Surgery surgery) {
        if (surgery.getDoctor() != null && surgery.getDoctor().getId() != null) {
            authAccessHelper.assertSelfOrRole(surgery.getDoctor().getId(), "ADMIN");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(surgeryService.createSurgery(surgery));
    }

    @PutMapping("/doctor/surgery/{surgeryId}")
    public ResponseEntity<Surgery> updateSurgery(
            @PathVariable Long surgeryId,
            @RequestBody Map<String, Object> payload) {
        return ResponseEntity.ok(surgeryService.updateSurgery(surgeryId, payload));
    }

    @GetMapping("/patient/{patientId}/surgeries")
    public ResponseEntity<List<Surgery>> getPatientSurgeries(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(surgeryService.getPatientSurgeries(patientId));
    }
}
