package com.hospital.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Consultation;
import com.hospital.entity.DischargeSummary;
import com.hospital.entity.DoctorAvailability;
import com.hospital.entity.HospitalBill;
import com.hospital.entity.LabTest;
import com.hospital.entity.PharmacyBill;
import com.hospital.entity.Prescription;
import com.hospital.entity.User;
import com.hospital.entity.Vital;
import com.hospital.repository.AdmissionRepository;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.ConsultationRepository;
import com.hospital.repository.DischargeSummaryRepository;
import com.hospital.repository.DoctorAvailabilityRepository;
import com.hospital.repository.HospitalBillRepository;
import com.hospital.repository.LabTestRepository;
import com.hospital.repository.PharmacyBillRepository;
import com.hospital.repository.PrescriptionRepository;
import com.hospital.repository.UserRepository;
import com.hospital.repository.VitalRepository;

@Service
public class PatientServiceImpl implements PatientService {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;
    private final ConsultationRepository consultationRepository;
    private final VitalRepository vitalRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final LabTestRepository labTestRepository;
    private final AdmissionRepository admissionRepository;
    private final DischargeSummaryRepository dischargeSummaryRepository;
    private final HospitalBillRepository hospitalBillRepository;
    private final PharmacyBillRepository pharmacyBillRepository;
    private final DoctorAvailabilityRepository doctorAvailabilityRepository;

    public PatientServiceImpl(
            AuthService authService,
            UserRepository userRepository,
            AppointmentRepository appointmentRepository,
            ConsultationRepository consultationRepository,
            VitalRepository vitalRepository,
            PrescriptionRepository prescriptionRepository,
            LabTestRepository labTestRepository,
            AdmissionRepository admissionRepository,
            DischargeSummaryRepository dischargeSummaryRepository,
            HospitalBillRepository hospitalBillRepository,
            PharmacyBillRepository pharmacyBillRepository,
            DoctorAvailabilityRepository doctorAvailabilityRepository) {

        this.authService = authService;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
        this.consultationRepository = consultationRepository;
        this.vitalRepository = vitalRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.labTestRepository = labTestRepository;
        this.admissionRepository = admissionRepository;
        this.dischargeSummaryRepository = dischargeSummaryRepository;
        this.hospitalBillRepository = hospitalBillRepository;
        this.pharmacyBillRepository = pharmacyBillRepository;
        this.doctorAvailabilityRepository = doctorAvailabilityRepository;
    }

    @Override
    public User registerPatient(User patient) {
        return authService.registerPatient(patient);
    }

    @Override
    public User getPatientById(Long patientId) {
        return userRepository.findById(patientId)
                .filter(u -> "PATIENT".equalsIgnoreCase(u.getRole()))
                .orElseThrow(() -> new RuntimeException("Patient not found"));
    }

    @Override
    public User getPatientByUhid(String uhid) {
        return userRepository.findByUhid(uhid)
                .orElseThrow(() -> new RuntimeException("Patient not found"));
    }

    @Override
    public synchronized Appointment bookAppointment(Appointment appointment) {
        if (appointment.getPatient() == null || appointment.getPatient().getId() == null) {
            throw new RuntimeException("Patient ID is required");
        }
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null) {
            throw new RuntimeException("Doctor ID is required");
        }
        if (appointment.getAppointmentDate() == null) {
            throw new RuntimeException("Appointment date is required");
        }
        if (appointment.getAppointmentTime() == null) {
            throw new RuntimeException("Appointment time is required");
        }

        User patient = getPatientById(appointment.getPatient().getId());
        User doctor = userRepository.findById(appointment.getDoctor().getId())
                .filter(u -> "DOCTOR".equalsIgnoreCase(u.getRole()))
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        if (!"ACTIVE".equalsIgnoreCase(doctor.getStatus())
                && !"APPROVED".equalsIgnoreCase(doctor.getStatus())) {
            throw new RuntimeException("Selected doctor is currently unavailable");
        }

        LocalDate date = appointment.getAppointmentDate();
        LocalTime time = appointment.getAppointmentTime();

        if (date.isBefore(LocalDate.now())) {
            throw new RuntimeException("Appointment date cannot be in the past");
        }
        if (date.equals(LocalDate.now()) && !time.isAfter(LocalTime.now())) {
            throw new RuntimeException("Selected time slot has already passed");
        }

        // Enforce doctor published availability slots
        List<DoctorAvailability> windows =
                doctorAvailabilityRepository.findByDoctorIdAndDate(doctor.getId(), date);
        if (windows.isEmpty()) {
            throw new RuntimeException(
                    "Doctor has not published available slots for " + date + ". Please pick another date.");
        }

        boolean matchesSlot = false;
        for (DoctorAvailability window : windows) {
            int step = window.getSlotDuration() != null && window.getSlotDuration() > 0
                    ? window.getSlotDuration()
                    : 30;
            LocalTime cursor = window.getStartTime();
            while (cursor != null && !cursor.plusMinutes(step).isAfter(window.getEndTime())) {
                if (cursor.equals(time)) {
                    matchesSlot = true;
                    break;
                }
                cursor = cursor.plusMinutes(step);
            }
            if (matchesSlot) break;
        }

        if (!matchesSlot) {
            throw new RuntimeException(
                    "Selected time is not within the doctor's available consultation slots.");
        }

        // Prevent double booking
        List<Appointment> existing = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusNotIn(
                        doctor.getId(), date, List.of("CANCELLED", "NO_SHOW")
                );
        boolean alreadyBooked = existing.stream()
                .anyMatch(a -> time.equals(a.getAppointmentTime()));
        if (alreadyBooked) {
            throw new RuntimeException("This slot is already booked. Please choose another time slot.");
        }

        appointment.setId(null);
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setStatus("PENDING");
        appointment.setVerified(false);
        appointment.setPatientVerified(false);
        appointment.setAppointmentId(
                "APT-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase()
        );

        return appointmentRepository.save(appointment);
    }

    @Override
    public Appointment verifyPatientAppointment(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        if (appointment.getPatient() == null || !appointment.getPatient().getId().equals(patientId)) {
            throw new RuntimeException("You are not authorized to verify this appointment");
        }

        String status = appointment.getStatus() == null ? "" : appointment.getStatus().toUpperCase();
        if ("CANCELLED".equals(status) || "NO_SHOW".equals(status) || "COMPLETED".equals(status)) {
            throw new RuntimeException("Cannot verify an appointment with status " + status);
        }

        appointment.setPatientVerified(true);
        return appointmentRepository.save(appointment);
    }

    @Override
    public Appointment cancelAppointment(Long appointmentId, Long patientId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        if (appointment.getPatient() == null || !appointment.getPatient().getId().equals(patientId)) {
            throw new RuntimeException("You are not authorized to cancel this appointment");
        }

        String status = appointment.getStatus() == null ? "" : appointment.getStatus().toUpperCase();
        if ("COMPLETED".equals(status) || "CANCELLED".equals(status)) {
            throw new RuntimeException("Cannot cancel an appointment with status " + status);
        }

        appointment.setStatus("CANCELLED");
        return appointmentRepository.save(appointment);
    }

    @Override
    public List<Appointment> getPatientAppointments(Long patientId) {
        return appointmentRepository.findByPatientId(patientId);
    }

    @Override
    public List<Consultation> getPatientConsultations(Long patientId) {
        return consultationRepository.findByPatientId(patientId);
    }

    @Override
    public List<Vital> getPatientVitals(Long patientId) {
        return vitalRepository.findByPatientId(patientId);
    }

    @Override
    public List<Prescription> getPatientPrescriptions(Long patientId) {
        return prescriptionRepository.findByPatientId(patientId);
    }

    @Override
    public List<LabTest> getPatientLabTests(Long patientId) {
        return labTestRepository.findByPatientId(patientId);
    }

    @Override
    public List<Admission> getPatientAdmissions(Long patientId) {
        return admissionRepository.findByPatientId(patientId);
    }

    @Override
    public DischargeSummary getDischargeSummary(Long admissionId) {
        return dischargeSummaryRepository.findByAdmissionId(admissionId)
                .orElseThrow(() -> new RuntimeException("Discharge summary not found"));
    }

    @Override
    public List<HospitalBill> getHospitalBills(Long patientId) {
        return hospitalBillRepository.findByPatientId(patientId);
    }

    @Override
    public List<PharmacyBill> getPharmacyBills(Long patientId) {
        return pharmacyBillRepository.findByPatientId(patientId);
    }
}
