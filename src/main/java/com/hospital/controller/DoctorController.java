package com.hospital.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Consultation;
import com.hospital.entity.DischargeSummary;
import com.hospital.entity.DoctorAvailability;
import com.hospital.entity.LabTest;
import com.hospital.entity.NursingNote;
import com.hospital.entity.Prescription;
import com.hospital.entity.User;
import com.hospital.entity.Vital;
import com.hospital.repository.AppointmentRepository;
import com.hospital.security.AuthAccessHelper;
import com.hospital.service.DoctorService;

@RestController
@RequestMapping("/doctor")
public class DoctorController {

    private final AppointmentRepository appointmentRepository;
    private final DoctorService doctorService;
    private final AuthAccessHelper authAccessHelper;

    public DoctorController(
            DoctorService doctorService,
            AppointmentRepository appointmentRepository,
            AuthAccessHelper authAccessHelper) {

        this.doctorService = doctorService;
        this.appointmentRepository = appointmentRepository;
        this.authAccessHelper = authAccessHelper;
    }

    // =========================================================
    // APPOINTMENTS
    // =========================================================

    @GetMapping("/{doctorId}/appointments")
    public ResponseEntity<List<Appointment>> getDoctorAppointments(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getDoctorAppointments(doctorId));
    }

    @GetMapping("/{doctorId}/appointments/status/{status}")
    public ResponseEntity<List<Appointment>> getDoctorAppointmentsByStatus(
            @PathVariable Long doctorId,
            @PathVariable String status) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getDoctorAppointmentsByStatus(doctorId, status));
    }

    // =========================================================
    // PATIENT DETAILS, VITALS & NURSING NOTES
    // =========================================================

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<?> getPatientById(@PathVariable Long patientId) {
        return ResponseEntity.ok(doctorService.getPatientById(patientId));
    }

    @GetMapping("/patient/{patientId}/vitals")
    public ResponseEntity<List<Vital>> getPatientVitals(@PathVariable Long patientId) {
        return ResponseEntity.ok(doctorService.getPatientVitals(patientId));
    }

    @GetMapping("/patient/{patientId}/notes")
    public ResponseEntity<List<NursingNote>> getPatientNursingNotes(@PathVariable Long patientId) {
        return ResponseEntity.ok(doctorService.getPatientNursingNotes(patientId));
    }

    @GetMapping("/patient/{patientId}/consultations")
    public ResponseEntity<List<Consultation>> getPatientConsultations(@PathVariable Long patientId) {
        return ResponseEntity.ok(doctorService.getPatientConsultations(patientId));
    }

    // =========================================================
    // CONSULTATION
    // =========================================================

    @PostMapping("/consultation")
    public ResponseEntity<?> createConsultation(@RequestBody Consultation consultation) {
        if (consultation.getDoctor() != null && consultation.getDoctor().getId() != null) {
            authAccessHelper.assertSelfOrRole(consultation.getDoctor().getId(), "ADMIN");
        }
        Consultation savedConsultation = doctorService.createConsultation(consultation);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedConsultation);
    }

    @GetMapping("/consultation/appointment/{appointmentId}")
    public ResponseEntity<?> getConsultationByAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(doctorService.getConsultationByAppointment(appointmentId));
    }

    @GetMapping("/{doctorId}/consultations")
    public ResponseEntity<List<Consultation>> getDoctorConsultations(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getDoctorConsultations(doctorId));
    }

    // =========================================================
    // PRESCRIPTIONS
    // =========================================================

    @PostMapping("/prescription")
    public ResponseEntity<?> createPrescription(@RequestBody Prescription prescription) {
        if (prescription.getDoctor() != null && prescription.getDoctor().getId() != null) {
            authAccessHelper.assertSelfOrRole(prescription.getDoctor().getId(), "ADMIN");
        }
        Prescription savedPrescription = doctorService.createPrescription(prescription);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedPrescription);
    }

    @GetMapping("/patient/{patientId}/prescriptions")
    public ResponseEntity<List<Prescription>> getPatientPrescriptions(@PathVariable Long patientId) {
        return ResponseEntity.ok(doctorService.getPatientPrescriptions(patientId));
    }

    @GetMapping("/{doctorId}/prescriptions")
    public ResponseEntity<List<Prescription>> getDoctorPrescriptions(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getDoctorPrescriptions(doctorId));
    }

    // =========================================================
    // LAB
    // =========================================================

    @PostMapping("/lab-test")
    public ResponseEntity<?> orderLabTest(@RequestBody LabTest labTest) {
        if (labTest.getDoctor() != null && labTest.getDoctor().getId() != null) {
            authAccessHelper.assertSelfOrRole(labTest.getDoctor().getId(), "ADMIN");
        }
        LabTest savedLabTest = doctorService.orderLabTest(labTest);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedLabTest);
    }

    @GetMapping("/patient/{patientId}/lab-tests")
    public ResponseEntity<List<LabTest>> getPatientLabTests(@PathVariable Long patientId) {
        return ResponseEntity.ok(doctorService.getPatientLabTests(patientId));
    }

    @GetMapping("/{doctorId}/lab-tests")
    public ResponseEntity<List<LabTest>> getDoctorLabTests(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getDoctorLabTests(doctorId));
    }

    // =========================================================
    // RECOMMENDATIONS
    // =========================================================

    @PutMapping("/consultation/{consultationId}/recommend-admission")
    public ResponseEntity<?> recommendAdmission(@PathVariable Long consultationId) {
        return ResponseEntity.ok(doctorService.recommendAdmission(consultationId));
    }

    @PutMapping("/consultation/{consultationId}/recommend-operation")
    public ResponseEntity<?> recommendOperation(@PathVariable Long consultationId) {
        return ResponseEntity.ok(doctorService.recommendOperation(consultationId));
    }

    @PutMapping("/consultation/{consultationId}/recommend-discharge")
    public ResponseEntity<?> recommendDischarge(@PathVariable Long consultationId) {
        return ResponseEntity.ok(doctorService.recommendDischarge(consultationId));
    }

    // =========================================================
    // DISCHARGE SUMMARY & ADMISSIONS
    // =========================================================

    @PostMapping("/{doctorId}/discharge-summary")
    public ResponseEntity<DischargeSummary> saveDischargeSummary(
            @PathVariable Long doctorId,
            @RequestBody Map<String, Object> payload) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(doctorService.saveDischargeSummary(doctorId, payload));
    }

    @GetMapping("/{doctorId}/admissions")
    public ResponseEntity<List<Admission>> getDoctorAdmissions(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getDoctorAdmissions(doctorId));
    }

    @GetMapping("/admission/{admissionId}")
    public ResponseEntity<Admission> getDoctorAdmissionById(@PathVariable Long admissionId) {
        User current = authAccessHelper.getCurrentUser();
        Long doctorId = "ADMIN".equalsIgnoreCase(current.getRole()) ? null : current.getId();
        return ResponseEntity.ok(doctorService.getDoctorAdmissionById(admissionId, doctorId));
    }

    @GetMapping("/{doctorId}/recommended-admissions")
    public ResponseEntity<List<Consultation>> getRecommendedAdmissions(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getRecommendedAdmissions(doctorId));
    }

    @PostMapping("/{doctorId}/recommend-admission")
    public ResponseEntity<Consultation> requestAdmission(
            @PathVariable Long doctorId,
            @RequestBody Map<String, Object> payload) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(doctorService.requestAdmission(doctorId, payload));
    }

    @PutMapping("/admission/{admissionId}/recommend-discharge")
    public ResponseEntity<Admission> recommendAdmissionDischarge(
            @PathVariable Long admissionId,
            @RequestBody(required = false) Map<String, Object> payload) {
        User current = authAccessHelper.getCurrentUser();
        Long doctorId = "ADMIN".equalsIgnoreCase(current.getRole()) ? null : current.getId();
        String notes = payload != null && payload.get("notes") != null
                ? String.valueOf(payload.get("notes"))
                : null;
        return ResponseEntity.ok(doctorService.recommendAdmissionDischarge(admissionId, doctorId, notes));
    }

    @GetMapping("/patient/{patientId}/discharge-summaries")
    public ResponseEntity<List<DischargeSummary>> getPatientDischargeSummaries(
            @PathVariable Long patientId) {
        return ResponseEntity.ok(doctorService.getPatientDischargeSummaries(patientId));
    }

    // =========================================================
    // SPECIALIZATIONS & PROFILE
    // =========================================================

    @GetMapping("/specializations")
    public ResponseEntity<List<String>> getSpecializations() {
        return ResponseEntity.ok(doctorService.getSpecializations());
    }

    @GetMapping("/specialization/{specialization}")
    public ResponseEntity<List<User>> getDoctorsBySpecialization(
            @PathVariable String specialization) {
        return ResponseEntity.ok(doctorService.getDoctorsBySpecialization(specialization));
    }

    @GetMapping("/{doctorId}")
    public ResponseEntity<?> getDoctorById(@PathVariable Long doctorId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.ok(doctorService.getDoctorById(doctorId));
    }

    @PutMapping("/appointment/{appointmentId}/verify")
    public ResponseEntity<?> verifyAppointment(@PathVariable Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));
        if (appointment.getDoctor() != null) {
            authAccessHelper.assertSelfOrRole(appointment.getDoctor().getId(), "ADMIN");
        }
        return ResponseEntity.ok(doctorService.verifyAppointment(appointmentId));
    }

    @GetMapping("/appointment/{appointmentId}/prescriptions")
    public ResponseEntity<?> getPrescriptionsByAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(doctorService.getPrescriptionsByAppointment(appointmentId));
    }

    @GetMapping("/appointment/{appointmentId}/vitals")
    public ResponseEntity<List<Vital>> getVitalsByAppointment(@PathVariable Long appointmentId) {
        return ResponseEntity.ok(doctorService.getVitalsByAppointment(appointmentId));
    }

    // =========================================================
    // DOCTOR AVAILABILITY & SLOTS
    // =========================================================

    @PostMapping("/{doctorId}/availability")
    public ResponseEntity<DoctorAvailability> addDoctorAvailability(
            @PathVariable Long doctorId,
            @RequestBody DoctorAvailability availability) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(doctorService.addDoctorAvailability(doctorId, availability));
    }

    @GetMapping("/{doctorId}/availability")
    public ResponseEntity<List<DoctorAvailability>> getDoctorAvailability(
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(doctorService.getDoctorAvailability(doctorId));
    }

    @DeleteMapping("/{doctorId}/availability/{availabilityId}")
    public ResponseEntity<Map<String, String>> deleteDoctorAvailability(
            @PathVariable Long doctorId,
            @PathVariable Long availabilityId) {
        authAccessHelper.assertSelfOrRole(doctorId, "ADMIN");
        doctorService.deleteDoctorAvailability(doctorId, availabilityId);
        return ResponseEntity.ok(Map.of("message", "Availability slot deleted"));
    }

    @GetMapping("/{doctorId}/available-slots")
    public ResponseEntity<Map<String, Object>> getAvailableSlots(
            @PathVariable Long doctorId,
            @RequestParam LocalDate date) {
        return ResponseEntity.ok(doctorService.getAvailableSlots(doctorId, date));
    }
}
