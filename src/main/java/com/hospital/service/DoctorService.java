package com.hospital.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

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

public interface DoctorService {

    // APPOINTMENTS
    List<Appointment> getDoctorAppointments(Long doctorId);

    List<Appointment> getDoctorAppointmentsByStatus(Long doctorId, String status);

    // PATIENT
    User getPatientById(Long patientId);

    // VITALS & NURSING NOTES
    List<Vital> getPatientVitals(Long patientId);

    List<NursingNote> getPatientNursingNotes(Long patientId);

    // CONSULTATION
    Consultation createConsultation(Consultation consultation);

    Consultation getConsultationByAppointment(Long appointmentId);

    List<Consultation> getDoctorConsultations(Long doctorId);

    List<Consultation> getPatientConsultations(Long patientId);

    // PRESCRIPTION
    Prescription createPrescription(Prescription prescription);

    List<Prescription> getPatientPrescriptions(Long patientId);

    List<Prescription> getDoctorPrescriptions(Long doctorId);

    // LAB
    LabTest orderLabTest(LabTest labTest);

    List<LabTest> getPatientLabTests(Long patientId);

    List<LabTest> getDoctorLabTests(Long doctorId);

    // RECOMMENDATIONS
    Consultation recommendAdmission(Long consultationId);

    Consultation recommendOperation(Long consultationId);

    Consultation recommendDischarge(Long consultationId);

    // DISCHARGE SUMMARY & ADMISSIONS
    DischargeSummary saveDischargeSummary(Long doctorId, Map<String, Object> payload);

    List<Admission> getDoctorAdmissions(Long doctorId);

    Admission getDoctorAdmissionById(Long admissionId, Long doctorId);

    List<Consultation> getRecommendedAdmissions(Long doctorId);

    Consultation requestAdmission(Long doctorId, Map<String, Object> payload);

    Admission recommendAdmissionDischarge(Long admissionId, Long doctorId, String notes);

    List<DischargeSummary> getPatientDischargeSummaries(Long patientId);

    // DOCTOR SEARCH
    List<String> getSpecializations();

    List<User> getDoctorsBySpecialization(String specialization);

    User getDoctorById(Long doctorId);

    Appointment verifyAppointment(Long appointmentId);

    List<Prescription> getPrescriptionsByAppointment(Long appointmentId);

    List<Vital> getVitalsByAppointment(Long appointmentId);

    // DOCTOR AVAILABILITY
    DoctorAvailability addDoctorAvailability(Long doctorId, DoctorAvailability availability);

    List<DoctorAvailability> getDoctorAvailability(Long doctorId);

    void deleteDoctorAvailability(Long doctorId, Long availabilityId);

    Map<String, Object> getAvailableSlots(Long doctorId, LocalDate date);
}
