package com.hospital.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Consultation;
import com.hospital.entity.DischargeSummary;
import com.hospital.entity.HospitalBill;
import com.hospital.entity.LabTest;
import com.hospital.entity.PharmacyBill;
import com.hospital.entity.Prescription;
import com.hospital.entity.User;
import com.hospital.entity.Vital;
import com.hospital.security.AuthAccessHelper;
import com.hospital.service.PatientService;

@RestController
@RequestMapping("/patient")
public class PatientController {

    private final PatientService patientService;
    private final AuthAccessHelper authAccessHelper;

    public PatientController(
            PatientService patientService,
            AuthAccessHelper authAccessHelper) {
        this.patientService = patientService;
        this.authAccessHelper = authAccessHelper;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerPatient(@RequestBody User patient) {
        User registeredPatient = patientService.registerPatient(patient);
        return ResponseEntity.status(HttpStatus.CREATED).body(registeredPatient);
    }

    @GetMapping("/{patientId}")
    public ResponseEntity<?> getPatientById(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientById(patientId));
    }

    @GetMapping("/uhid/{uhid}")
    public ResponseEntity<?> getPatientByUhid(@PathVariable String uhid) {
        User patient = patientService.getPatientByUhid(uhid);
        authAccessHelper.assertSelfOrRole(patient.getId(), "ADMIN");
        return ResponseEntity.ok(patient);
    }

    @PostMapping("/appointment")
    public ResponseEntity<?> bookAppointment(@RequestBody Appointment appointment) {
        if (appointment.getPatient() != null && appointment.getPatient().getId() != null) {
            authAccessHelper.assertSelfOrRole(appointment.getPatient().getId(), "ADMIN");
        }
        Appointment savedAppointment = patientService.bookAppointment(appointment);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedAppointment);
    }

    @PutMapping("/appointment/{appointmentId}/verify")
    public ResponseEntity<?> verifyAppointment(@PathVariable Long appointmentId) {
        User current = authAccessHelper.getCurrentUser();
        return ResponseEntity.ok(patientService.verifyPatientAppointment(appointmentId, current.getId()));
    }

    @PutMapping("/appointment/{appointmentId}/cancel")
    public ResponseEntity<?> cancelAppointment(@PathVariable Long appointmentId) {
        User current = authAccessHelper.getCurrentUser();
        return ResponseEntity.ok(patientService.cancelAppointment(appointmentId, current.getId()));
    }

    @GetMapping("/{patientId}/appointments")
    public ResponseEntity<List<Appointment>> getPatientAppointments(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientAppointments(patientId));
    }

    @GetMapping("/{patientId}/consultations")
    public ResponseEntity<List<Consultation>> getPatientConsultations(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientConsultations(patientId));
    }

    @GetMapping("/{patientId}/vitals")
    public ResponseEntity<List<Vital>> getPatientVitals(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientVitals(patientId));
    }

    @GetMapping("/{patientId}/prescriptions")
    public ResponseEntity<List<Prescription>> getPatientPrescriptions(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientPrescriptions(patientId));
    }

    @GetMapping("/{patientId}/lab-tests")
    public ResponseEntity<List<LabTest>> getPatientLabTests(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientLabTests(patientId));
    }

    @GetMapping("/{patientId}/lab-reports")
    public ResponseEntity<List<LabTest>> getPatientLabReports(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientLabTests(patientId));
    }

    @GetMapping("/{patientId}/admissions")
    public ResponseEntity<List<Admission>> getPatientAdmissions(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPatientAdmissions(patientId));
    }

    @GetMapping("/admission/{admissionId}/discharge-summary")
    public ResponseEntity<?> getDischargeSummary(@PathVariable Long admissionId) {
        DischargeSummary summary = patientService.getDischargeSummary(admissionId);
        if (summary.getPatient() != null) {
            authAccessHelper.assertSelfOrRole(summary.getPatient().getId(), "ADMIN");
        }
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/{patientId}/hospital-bills")
    public ResponseEntity<List<HospitalBill>> getHospitalBills(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getHospitalBills(patientId));
    }

    @GetMapping("/{patientId}/bills")
    public ResponseEntity<List<HospitalBill>> getBills(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getHospitalBills(patientId));
    }

    @GetMapping("/{patientId}/pharmacy-bills")
    public ResponseEntity<List<PharmacyBill>> getPharmacyBills(@PathVariable Long patientId) {
        authAccessHelper.assertSelfOrRole(patientId, "ADMIN");
        return ResponseEntity.ok(patientService.getPharmacyBills(patientId));
    }
}
