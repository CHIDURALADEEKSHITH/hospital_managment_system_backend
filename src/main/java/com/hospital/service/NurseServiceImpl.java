package com.hospital.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.NursingNote;
import com.hospital.entity.User;
import com.hospital.entity.Vital;
import com.hospital.repository.AdmissionRepository;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.NursingNoteRepository;
import com.hospital.repository.UserRepository;
import com.hospital.repository.VitalRepository;

@Service
public class NurseServiceImpl implements NurseService {

    private final UserRepository userRepository;
    private final VitalRepository vitalRepository;
    private final AppointmentRepository appointmentRepository;
    private final AdmissionRepository admissionRepository;
    private final NursingNoteRepository nursingNoteRepository;

    public NurseServiceImpl(
            UserRepository userRepository,
            VitalRepository vitalRepository,
            AppointmentRepository appointmentRepository,
            AdmissionRepository admissionRepository,
            NursingNoteRepository nursingNoteRepository) {

        this.userRepository = userRepository;
        this.vitalRepository = vitalRepository;
        this.appointmentRepository = appointmentRepository;
        this.admissionRepository = admissionRepository;
        this.nursingNoteRepository = nursingNoteRepository;
    }

    @Override
    public List<User> getPatients(Long nurseId) {
        return userRepository.findByRole("PATIENT");
    }

    @Override
    @Transactional
    public Vital recordVitals(Vital vital) {
        if (vital.getPatient() == null || vital.getPatient().getId() == null) {
            throw new RuntimeException("Patient ID is required");
        }
        if (vital.getAppointment() == null || vital.getAppointment().getId() == null) {
            throw new RuntimeException("Appointment ID is required");
        }

        User patient = userRepository.findById(vital.getPatient().getId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        Appointment appointment = appointmentRepository.findById(vital.getAppointment().getId())
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        if (appointment.getPatient() == null || appointment.getPatient().getId() == null
                || !appointment.getPatient().getId().equals(patient.getId())) {
            throw new RuntimeException("Appointment does not belong to this patient");
        }

        String apptStatus = appointment.getStatus() == null ? "" : appointment.getStatus().trim().toUpperCase();
        if ("CANCELLED".equals(apptStatus) || "NO_SHOW".equals(apptStatus) || "COMPLETED".equals(apptStatus)) {
            throw new RuntimeException(
                    "Cannot record vitals for a " + apptStatus + " appointment. Please select a Confirmed or Checked-In appointment.");
        }

        if (!appointment.isPatientVerified()) {
            throw new RuntimeException("Appointment verification has not been done by the patient yet.");
        }

        if (!"CONFIRMED".equals(apptStatus) && !"CHECKED_IN".equals(apptStatus)) {
            throw new RuntimeException(
                    "Appointment confirmation by receptionist is not done yet. Vitals can only be recorded after confirmation.");
        }

        // Upsert by appointment to respect @OneToOne appointment constraint
        Vital target = vitalRepository.findTopByAppointmentIdOrderByIdDesc(appointment.getId())
                .orElseGet(Vital::new);

        target.setPatient(patient);
        target.setAppointment(appointment);
        target.setTemperature(vital.getTemperature());
        target.setWeight(vital.getWeight());
        target.setHeight(vital.getHeight());
        target.setBloodPressure(vital.getBloodPressure());
        target.setPulse(vital.getPulse());
        target.setSpo2(vital.getSpo2());
        target.setRespiratoryRate(vital.getRespiratoryRate());
        target.setNursingNotes(vital.getNursingNotes());
        target.setRecordedAt(vital.getRecordedAt() != null ? vital.getRecordedAt() : LocalDateTime.now());

        return vitalRepository.save(target);
    }

    @Override
    public List<Vital> getVitalsByAppointment(Long appointmentId) {
        return vitalRepository.findByAppointmentId(appointmentId);
    }

    @Override
    public List<Vital> getPatientVitals(Long patientId) {
        return vitalRepository.findByPatientId(patientId);
    }

    @Override
    public List<Appointment> getPatientAppointments(Long patientId) {
        return appointmentRepository.findByPatientId(patientId);
    }

    @Override
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

    @Override
    public List<Admission> getAdmittedPatients(Long nurseId) {
        return admissionRepository.findByStatus("ADMITTED");
    }

    @Override
    public NursingNote addNursingNote(Map<String, Object> payload) {
        if (payload == null || payload.get("patientId") == null) {
            throw new RuntimeException("Patient ID is required");
        }
        String noteText = payload.get("note") == null ? "" : String.valueOf(payload.get("note")).trim();
        if (noteText.isEmpty()) {
            throw new RuntimeException("Nursing note cannot be empty");
        }

        Long patientId = Long.parseLong(String.valueOf(payload.get("patientId")));
        User patient = userRepository.findById(patientId)
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        NursingNote note = new NursingNote();
        note.setPatient(patient);
        note.setNote(noteText);
        note.setNoteType(
                payload.get("noteType") != null && !String.valueOf(payload.get("noteType")).isBlank()
                        ? String.valueOf(payload.get("noteType")).trim().toUpperCase()
                        : "GENERAL"
        );
        note.setCreatedAt(LocalDateTime.now());

        if (payload.get("nurseId") != null && !String.valueOf(payload.get("nurseId")).isBlank()) {
            Long nurseId = Long.parseLong(String.valueOf(payload.get("nurseId")));
            userRepository.findById(nurseId).ifPresent(note::setNurse);
        }

        if (payload.get("admissionId") != null && !String.valueOf(payload.get("admissionId")).isBlank()) {
            Long admissionId = Long.parseLong(String.valueOf(payload.get("admissionId")));
            admissionRepository.findById(admissionId).ifPresent(note::setAdmission);
        } else {
            List<Admission> active = admissionRepository.findByPatientIdAndStatus(patientId, "ADMITTED");
            if (!active.isEmpty()) {
                note.setAdmission(active.get(0));
            }
        }

        if (payload.get("appointmentId") != null && !String.valueOf(payload.get("appointmentId")).isBlank()) {
            Long appointmentId = Long.parseLong(String.valueOf(payload.get("appointmentId")));
            appointmentRepository.findById(appointmentId).ifPresent(note::setAppointment);
        }

        return nursingNoteRepository.save(note);
    }

    @Override
    public List<NursingNote> getPatientNursingNotes(Long patientId) {
        return nursingNoteRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
    }
}
