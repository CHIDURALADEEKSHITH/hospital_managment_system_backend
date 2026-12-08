package com.hospital.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Consultation;
import com.hospital.entity.HospitalBill;
import com.hospital.entity.User;
import com.hospital.service.ReceptionistService;

@RestController
@RequestMapping("/receptionist")
public class ReceptionistController {

    private final ReceptionistService receptionistService;

    public ReceptionistController(ReceptionistService receptionistService) {
        this.receptionistService = receptionistService;
    }

    // =========================================================
    // APPOINTMENTS
    // =========================================================

    @GetMapping("/appointments")
    public ResponseEntity<List<Appointment>> getAllAppointments() {
        return ResponseEntity.ok(receptionistService.getAllAppointments());
    }

    @GetMapping("/{userId}/appointments")
    public ResponseEntity<List<Appointment>> getReceptionistAppointments(@PathVariable Long userId) {
        return ResponseEntity.ok(receptionistService.getAllAppointments());
    }

    @GetMapping("/appointment/{appointmentId}")
    public ResponseEntity<?> getAppointmentByAppointmentId(@PathVariable String appointmentId) {
        return ResponseEntity.ok(receptionistService.getAppointmentByAppointmentId(appointmentId));
    }

    @PutMapping("/appointment/{appointmentId}/confirm")
    public ResponseEntity<?> confirmAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(receptionistService.confirmAppointment(appointmentId));
    }

    @PutMapping("/appointment/{appointmentId}/cancel")
    public ResponseEntity<?> cancelAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(receptionistService.cancelAppointment(appointmentId));
    }

    @PutMapping("/appointment/{appointmentId}/check-in")
    public ResponseEntity<?> checkInAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(receptionistService.checkInAppointment(appointmentId));
    }

    @PutMapping("/appointment/{appointmentId}/no-show")
    public ResponseEntity<?> markNoShow(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(receptionistService.markNoShow(appointmentId));
    }

    @PostMapping("/appointment")
    public ResponseEntity<?> createAppointment(@RequestBody Appointment appointment) {
        Appointment savedAppointment = receptionistService.createAppointment(appointment);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedAppointment);
    }

    // =========================================================
    // PATIENT SEARCH & WALK-IN
    // =========================================================

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<User> getPatientById(@PathVariable Long patientId) {
        return ResponseEntity.ok(receptionistService.getPatientById(patientId));
    }

    @GetMapping("/patient/uhid/{uhid}")
    public ResponseEntity<?> searchPatientByUhid(@PathVariable String uhid) {
        return ResponseEntity.ok(receptionistService.searchPatientByUhid(uhid));
    }

    @GetMapping("/patient/mobile/{mobile}")
    public ResponseEntity<?> searchPatientByMobile(@PathVariable String mobile) {
        return ResponseEntity.ok(receptionistService.searchPatientByMobile(mobile));
    }

    @GetMapping("/patient/name/{name}")
    public ResponseEntity<?> searchPatientByName(@PathVariable String name) {
        return ResponseEntity.ok(receptionistService.searchPatientsByName(name));
    }

    @PostMapping("/patient")
    public ResponseEntity<?> registerWalkInPatient(@RequestBody User patient) {
        User savedPatient = receptionistService.registerWalkInPatient(patient);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedPatient);
    }

    // =========================================================
    // ADMISSIONS & RECOMMENDATIONS
    // =========================================================

    @GetMapping("/admissions")
    public ResponseEntity<List<Admission>> getAllAdmissions() {
        return ResponseEntity.ok(receptionistService.getAllAdmissions());
    }

    @GetMapping("/recommended-admissions")
    public ResponseEntity<List<Consultation>> getRecommendedAdmissions() {
        return ResponseEntity.ok(receptionistService.getRecommendedAdmissions());
    }

    @GetMapping("/recommended-discharges")
    public ResponseEntity<List<Admission>> getRecommendedDischarges() {
        return ResponseEntity.ok(receptionistService.getRecommendedDischarges());
    }

    @GetMapping("/nurses")
    public ResponseEntity<List<User>> getAvailableNurses() {
        return ResponseEntity.ok(receptionistService.getAvailableNurses());
    }

    @GetMapping("/doctors")
    public ResponseEntity<List<User>> getAvailableDoctors() {
        return ResponseEntity.ok(receptionistService.getAvailableDoctors());
    }

    @PostMapping("/admission")
    public ResponseEntity<?> createAdmission(@RequestBody Admission admission) {
        Admission savedAdmission = receptionistService.createAdmission(admission);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedAdmission);
    }

    @PutMapping("/admission/{admissionId}/assign-nurse/{nurseId}")
    public ResponseEntity<Admission> assignNurse(
            @PathVariable Long admissionId,
            @PathVariable Long nurseId) {
        return ResponseEntity.ok(receptionistService.assignNurseToAdmission(admissionId, nurseId));
    }

    @PutMapping("/admission/{admissionId}/discharge")
    public ResponseEntity<?> processDischarge(@PathVariable Long admissionId) {
        return ResponseEntity.ok(receptionistService.processDischarge(admissionId));
    }

    @GetMapping("/patient/{patientId}/admissions")
    public ResponseEntity<?> getPatientAdmissions(@PathVariable Long patientId) {
        return ResponseEntity.ok(receptionistService.getPatientAdmissions(patientId));
    }

    // =========================================================
    // BILLING
    // =========================================================

    @GetMapping("/billing")
    public ResponseEntity<List<HospitalBill>> getAllHospitalBills() {
        return ResponseEntity.ok(receptionistService.getAllHospitalBills());
    }

    @GetMapping("/patient/{patientId}/billing")
    public ResponseEntity<List<HospitalBill>> getPatientHospitalBills(@PathVariable Long patientId) {
        return ResponseEntity.ok(receptionistService.getPatientHospitalBills(patientId));
    }

    @PostMapping("/billing")
    public ResponseEntity<?> createHospitalBill(@RequestBody HospitalBill hospitalBill) {
        HospitalBill savedBill = receptionistService.createHospitalBill(hospitalBill);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedBill);
    }

    @GetMapping("/billing/{billId}")
    public ResponseEntity<?> getHospitalBill(@PathVariable Long billId) {
        return ResponseEntity.ok(receptionistService.getHospitalBill(billId));
    }

    @PutMapping("/billing/{billId}/payment")
    public ResponseEntity<?> completeHospitalPayment(@PathVariable Long billId) {
        return ResponseEntity.ok(receptionistService.completeHospitalPayment(billId));
    }

    @PutMapping("/billing/{billId}/final-payment")
    public ResponseEntity<?> completeFinalBilling(@PathVariable Long billId) {
        return ResponseEntity.ok(receptionistService.completeFinalBilling(billId));
    }
}
