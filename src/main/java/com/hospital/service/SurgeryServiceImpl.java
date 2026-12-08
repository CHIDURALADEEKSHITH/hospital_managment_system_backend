package com.hospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Consultation;
import com.hospital.entity.Surgery;
import com.hospital.entity.User;
import com.hospital.repository.AdmissionRepository;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.ConsultationRepository;
import com.hospital.repository.SurgeryRepository;
import com.hospital.repository.UserRepository;

@Service
public class SurgeryServiceImpl implements SurgeryService {

    private final SurgeryRepository surgeryRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final AdmissionRepository admissionRepository;
    private final ConsultationRepository consultationRepository;

    public SurgeryServiceImpl(
            SurgeryRepository surgeryRepository,
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            AdmissionRepository admissionRepository,
            ConsultationRepository consultationRepository) {
        this.surgeryRepository = surgeryRepository;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.admissionRepository = admissionRepository;
        this.consultationRepository = consultationRepository;
    }

    @Override
    public List<Surgery> getAllSurgeries() {
        return surgeryRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public List<Surgery> getDoctorSurgeries(Long doctorId) {
        return surgeryRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId);
    }

    @Override
    public List<Surgery> getPatientSurgeries(Long patientId) {
        return surgeryRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
    }

    @Override
    public Surgery createSurgery(Surgery surgery) {
        if (surgery.getPatient() == null || surgery.getPatient().getId() == null) {
            throw new RuntimeException("Patient ID is required");
        }
        if (surgery.getSurgeryName() == null || surgery.getSurgeryName().isBlank()) {
            throw new RuntimeException("Surgery / procedure name is required");
        }

        User patient = userRepository.findById(surgery.getPatient().getId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        surgery.setPatient(patient);

        if (surgery.getDoctor() != null && surgery.getDoctor().getId() != null) {
            User doctor = userRepository.findById(surgery.getDoctor().getId())
                    .orElseThrow(() -> new RuntimeException("Doctor not found"));
            surgery.setDoctor(doctor);
        }

        if (surgery.getAppointment() != null && surgery.getAppointment().getId() != null) {
            Appointment appointment = appointmentRepository.findById(surgery.getAppointment().getId())
                    .orElseThrow(() -> new RuntimeException("Appointment not found"));
            surgery.setAppointment(appointment);
            if (surgery.getDoctor() == null && appointment.getDoctor() != null) {
                surgery.setDoctor(appointment.getDoctor());
            }
        }

        if (surgery.getConsultation() != null && surgery.getConsultation().getId() != null) {
            Consultation consultation = consultationRepository.findById(surgery.getConsultation().getId())
                    .orElseThrow(() -> new RuntimeException("Consultation not found"));
            surgery.setConsultation(consultation);
        }

        if (surgery.getAdmission() != null && surgery.getAdmission().getId() != null) {
            Admission admission = admissionRepository.findById(surgery.getAdmission().getId())
                    .orElseThrow(() -> new RuntimeException("Admission not found"));
            surgery.setAdmission(admission);
        } else {
            List<Admission> active = admissionRepository.findByPatientIdAndStatus(patient.getId(), "ADMITTED");
            if (!active.isEmpty()) {
                surgery.setAdmission(active.get(0));
            }
        }

        surgery.setId(null);
        surgery.setSurgeryName(surgery.getSurgeryName().trim());
        if (surgery.getStatus() == null || surgery.getStatus().isBlank()) {
            surgery.setStatus(surgery.getScheduledDate() != null ? "SCHEDULED" : "RECOMMENDED");
        } else {
            surgery.setStatus(surgery.getStatus().trim().toUpperCase());
        }
        if (surgery.getCreatedAt() == null) {
            surgery.setCreatedAt(LocalDateTime.now());
        }
        if (surgery.getEstimatedCost() != null && surgery.getEstimatedCost() < 0) {
            throw new RuntimeException("Estimated cost cannot be negative");
        }

        return surgeryRepository.save(surgery);
    }

    @Override
    public Surgery updateSurgery(Long surgeryId, Map<String, Object> updates) {
        Surgery existing = surgeryRepository.findById(surgeryId)
                .orElseThrow(() -> new RuntimeException("Surgery record not found"));

        applySurgeryFields(existing, updates);
        return surgeryRepository.save(existing);
    }

    @Override
    public Surgery scheduleSurgery(Long surgeryId, Map<String, Object> payload) {
        Surgery existing = surgeryRepository.findById(surgeryId)
                .orElseThrow(() -> new RuntimeException("Surgery record not found"));

        applySurgeryFields(existing, payload);
        if (existing.getScheduledDate() != null && "RECOMMENDED".equalsIgnoreCase(existing.getStatus())) {
            existing.setStatus("SCHEDULED");
        }
        return surgeryRepository.save(existing);
    }

    private void applySurgeryFields(Surgery surgery, Map<String, Object> payload) {
        if (payload == null) {
            return;
        }
        if (payload.get("surgeryName") instanceof String name && !name.isBlank()) {
            surgery.setSurgeryName(name.trim());
        }
        if (payload.get("surgeryType") instanceof String type) {
            surgery.setSurgeryType(type.trim());
        }
        if (payload.get("operationTheater") instanceof String ot) {
            surgery.setOperationTheater(ot.trim());
        }
        if (payload.get("preOpNotes") instanceof String preOp) {
            surgery.setPreOpNotes(preOp);
        }
        if (payload.get("postOpNotes") instanceof String postOp) {
            surgery.setPostOpNotes(postOp);
        }
        if (payload.get("scheduledDate") != null) {
            String rawDate = String.valueOf(payload.get("scheduledDate")).trim();
            surgery.setScheduledDate(rawDate.isEmpty() ? null : LocalDate.parse(rawDate));
        }
        if (payload.get("scheduledTime") != null) {
            String rawTime = String.valueOf(payload.get("scheduledTime")).trim();
            surgery.setScheduledTime(rawTime.isEmpty() ? null : LocalTime.parse(rawTime));
        }
        if (payload.get("estimatedCost") != null && !String.valueOf(payload.get("estimatedCost")).isBlank()) {
            double cost = Double.parseDouble(String.valueOf(payload.get("estimatedCost")));
            if (cost < 0) {
                throw new RuntimeException("Estimated cost cannot be negative");
            }
            surgery.setEstimatedCost(cost);
        }
        if (payload.get("status") instanceof String status && !status.isBlank()) {
            surgery.setStatus(status.trim().toUpperCase());
        }
    }
}
