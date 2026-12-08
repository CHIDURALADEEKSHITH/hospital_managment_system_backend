package com.hospital.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.NursingNote;
import com.hospital.entity.Vital;
import com.hospital.security.AuthAccessHelper;
import com.hospital.service.NurseService;

@RestController
@RequestMapping("/nurse")
public class NurseController {

    private final NurseService nurseService;
    private final AuthAccessHelper authAccessHelper;

    public NurseController(
            NurseService nurseService,
            AuthAccessHelper authAccessHelper) {
        this.nurseService = nurseService;
        this.authAccessHelper = authAccessHelper;
    }

    @GetMapping("/{nurseId}/patients")
    public ResponseEntity<?> getPatients(@PathVariable Long nurseId) {
        authAccessHelper.assertSelfOrRole(nurseId, "ADMIN");
        return ResponseEntity.ok(nurseService.getPatients(nurseId));
    }

    @GetMapping("/{nurseId}/admitted-patients")
    public ResponseEntity<List<Admission>> getAdmittedPatients(@PathVariable Long nurseId) {
        authAccessHelper.assertSelfOrRole(nurseId, "ADMIN");
        return ResponseEntity.ok(nurseService.getAdmittedPatients(nurseId));
    }

    @GetMapping("/appointments")
    public ResponseEntity<List<Appointment>> getAllAppointments() {
        return ResponseEntity.ok(nurseService.getAllAppointments());
    }

    @PostMapping("/vitals")
    public ResponseEntity<?> recordVitals(@RequestBody Vital vital) {
        Vital savedVital = nurseService.recordVitals(vital);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedVital);
    }

    @GetMapping("/appointment/{appointmentId}/vitals")
    public ResponseEntity<List<Vital>> getVitalsByAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(nurseService.getVitalsByAppointment(appointmentId));
    }

    @GetMapping("/patient/{patientId}/vitals")
    public ResponseEntity<List<Vital>> getPatientVitals(@PathVariable Long patientId) {
        return ResponseEntity.ok(nurseService.getPatientVitals(patientId));
    }

    @GetMapping("/patient/{patientId}/appointments")
    public ResponseEntity<List<Appointment>> getPatientAppointments(@PathVariable Long patientId) {
        return ResponseEntity.ok(nurseService.getPatientAppointments(patientId));
    }

    @PostMapping("/notes")
    public ResponseEntity<NursingNote> addNursingNote(@RequestBody Map<String, Object> payload) {
        if (!payload.containsKey("nurseId") || payload.get("nurseId") == null) {
            payload.put("nurseId", authAccessHelper.getCurrentUser().getId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(nurseService.addNursingNote(payload));
    }

    @GetMapping("/patient/{patientId}/notes")
    public ResponseEntity<List<NursingNote>> getPatientNursingNotes(@PathVariable Long patientId) {
        return ResponseEntity.ok(nurseService.getPatientNursingNotes(patientId));
    }
}
