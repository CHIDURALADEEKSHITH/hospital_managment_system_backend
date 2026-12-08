package com.hospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Bed;
import com.hospital.entity.Consultation;
import com.hospital.entity.DoctorAvailability;
import com.hospital.entity.HospitalBill;
import com.hospital.entity.User;
import com.hospital.repository.AdmissionRepository;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.BedRepository;
import com.hospital.repository.ConsultationRepository;
import com.hospital.repository.DischargeSummaryRepository;
import com.hospital.repository.DoctorAvailabilityRepository;
import com.hospital.repository.HospitalBillRepository;
import com.hospital.repository.UserRepository;

@Service
public class ReceptionistServiceImpl implements ReceptionistService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final AdmissionRepository admissionRepository;
    private final HospitalBillRepository hospitalBillRepository;
    private final BedRepository bedRepository;
    private final ConsultationRepository consultationRepository;
    private final DischargeSummaryRepository dischargeSummaryRepository;
    private final DoctorAvailabilityRepository doctorAvailabilityRepository;
    private final AuthService authService;

    public ReceptionistServiceImpl(
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            AdmissionRepository admissionRepository,
            HospitalBillRepository hospitalBillRepository,
            BedRepository bedRepository,
            ConsultationRepository consultationRepository,
            DischargeSummaryRepository dischargeSummaryRepository,
            DoctorAvailabilityRepository doctorAvailabilityRepository,
            AuthService authService) {

        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.admissionRepository = admissionRepository;
        this.hospitalBillRepository = hospitalBillRepository;
        this.bedRepository = bedRepository;
        this.consultationRepository = consultationRepository;
        this.dischargeSummaryRepository = dischargeSummaryRepository;
        this.doctorAvailabilityRepository = doctorAvailabilityRepository;
        this.authService = authService;
    }

    // =========================================================
    // APPOINTMENTS
    // =========================================================

    @Override
    public Appointment getAppointmentByAppointmentId(String appointmentId) {
        return appointmentRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));
    }

    @Override
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

    @Override
    public Appointment confirmAppointment(Long appointmentId) {
        Appointment appointment = getAppointment(appointmentId);
        String status = appointment.getStatus() == null ? "" : appointment.getStatus().trim().toUpperCase();
        if ("CANCELLED".equals(status) || "NO_SHOW".equals(status) || "COMPLETED".equals(status)) {
            throw new RuntimeException("Cannot confirm an appointment with status " + status);
        }
        if (!appointment.isPatientVerified()) {
            throw new RuntimeException("Patient has not verified this appointment yet. Please ask the patient to verify first.");
        }
        appointment.setStatus("CONFIRMED");
        return appointmentRepository.save(appointment);
    }

    @Override
    public Appointment cancelAppointment(Long appointmentId) {
        Appointment appointment = getAppointment(appointmentId);
        appointment.setStatus("CANCELLED");
        return appointmentRepository.save(appointment);
    }

    @Override
    public Appointment checkInAppointment(Long appointmentId) {
        Appointment appointment = getAppointment(appointmentId);
        String status = appointment.getStatus() == null ? "" : appointment.getStatus().trim().toUpperCase();
        if (!appointment.isPatientVerified()) {
            throw new RuntimeException("Patient has not verified this appointment yet.");
        }
        if (!"CONFIRMED".equals(status) && !"CHECKED_IN".equals(status)) {
            throw new RuntimeException("Appointment must be confirmed before check-in.");
        }
        appointment.setStatus("CHECKED_IN");
        return appointmentRepository.save(appointment);
    }

    @Override
    public Appointment markNoShow(Long appointmentId) {
        Appointment appointment = getAppointment(appointmentId);
        appointment.setStatus("NO_SHOW");
        return appointmentRepository.save(appointment);
    }

    @Override
    public synchronized Appointment createAppointment(Appointment appointment) {
        if (appointment.getPatient() == null || appointment.getPatient().getId() == null) {
            throw new RuntimeException("Patient is required");
        }
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null) {
            throw new RuntimeException("Doctor is required");
        }
        if (appointment.getAppointmentDate() == null || appointment.getAppointmentTime() == null) {
            throw new RuntimeException("Appointment date and time are required");
        }

        User patient = userRepository.findById(appointment.getPatient().getId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        User doctor = userRepository.findById(appointment.getDoctor().getId())
                .filter(u -> "DOCTOR".equalsIgnoreCase(u.getRole()))
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        LocalDate date = appointment.getAppointmentDate();
        LocalTime time = appointment.getAppointmentTime();

        if (date.isBefore(LocalDate.now())) {
            throw new RuntimeException("Appointment date cannot be in the past");
        }

        List<DoctorAvailability> windows =
                doctorAvailabilityRepository.findByDoctorIdAndDate(doctor.getId(), date);
        if (windows.isEmpty()) {
            throw new RuntimeException("Doctor has no published availability slots for " + date);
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
            throw new RuntimeException("Selected time is not within the doctor's available slots");
        }

        List<Appointment> existing = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusNotIn(
                        doctor.getId(), date, List.of("CANCELLED", "NO_SHOW")
                );
        if (existing.stream().anyMatch(a -> time.equals(a.getAppointmentTime()))) {
            throw new RuntimeException("This time slot is already booked");
        }

        appointment.setId(null);
        appointment.setAppointmentId(
                "APT-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase()
        );
        appointment.setStatus("PENDING");
        appointment.setVerified(false);
        appointment.setPatientVerified(true);
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);

        return appointmentRepository.save(appointment);
    }

    // =========================================================
    // WALK-IN PATIENT REGISTRATION & SEARCH
    // =========================================================

    @Override
    public User registerWalkInPatient(User user) {
        return authService.registerWalkInPatient(user);
    }

    @Override
    public User getPatientById(Long patientId) {
        return userRepository.findById(patientId)
                .filter(u -> "PATIENT".equalsIgnoreCase(u.getRole()))
                .orElseThrow(() -> new RuntimeException("Patient not found"));
    }

    @Override
    public User searchPatientByUhid(String uhid) {
        String value = uhid == null ? "" : uhid.trim();
        try {
            Long patientId = Long.parseLong(value);
            return userRepository.findById(patientId)
                    .filter(user -> "PATIENT".equalsIgnoreCase(user.getRole()))
                    .orElseThrow(() -> new RuntimeException("Patient not found"));
        } catch (NumberFormatException e) {
            return userRepository.findByUhid(value)
                    .orElseThrow(() -> new RuntimeException("Patient not found"));
        }
    }

    @Override
    public User searchPatientByMobile(String mobile) {
        return userRepository.findByMobileAndRole(mobile.trim(), "PATIENT")
                .orElseThrow(() -> new RuntimeException("Patient not found"));
    }

    @Override
    public List<User> searchPatientsByName(String name) {
        List<User> matches = userRepository.findByFullNameContainingIgnoreCaseAndRole(name.trim(), "PATIENT");
        if (matches.isEmpty()) {
            throw new RuntimeException("Patient not found");
        }
        return matches;
    }

    @Override
    public User searchPatientByName(String name) {
        return searchPatientsByName(name).get(0);
    }

    // =========================================================
    // ADMISSIONS & NURSE ASSIGNMENT
    // =========================================================

    @Override
    public Admission createAdmission(Admission admission) {
        if (admission.getPatient() == null || admission.getPatient().getId() == null) {
            throw new RuntimeException("Patient ID is required");
        }
        if (admission.getDoctor() == null || admission.getDoctor().getId() == null) {
            throw new RuntimeException("Doctor ID is required");
        }

        boolean isEmergency = "EMERGENCY".equalsIgnoreCase(admission.getAdmissionType());
        if (!isEmergency && (admission.getAppointment() == null || admission.getAppointment().getId() == null)) {
            throw new RuntimeException("Appointment ID is required for non-emergency admission");
        }

        User patient = userRepository.findById(admission.getPatient().getId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        User doctor = userRepository.findById(admission.getDoctor().getId())
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        boolean patientAlreadyAdmitted = !admissionRepository
                .findByPatientIdAndStatus(patient.getId(), "ADMITTED")
                .isEmpty();
        if (patientAlreadyAdmitted) {
            throw new RuntimeException("Patient already has an active inpatient admission");
        }

        Appointment appointment = null;
        if (admission.getAppointment() != null && admission.getAppointment().getId() != null) {
            appointment = appointmentRepository.findById(admission.getAppointment().getId())
                    .orElseThrow(() -> new RuntimeException("Appointment not found"));

            if (appointment.getPatient() == null || appointment.getPatient().getId() == null
                    || !appointment.getPatient().getId().equals(patient.getId())) {
                throw new RuntimeException("Appointment does not belong to this patient");
            }
            if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null
                    || !appointment.getDoctor().getId().equals(doctor.getId())) {
                throw new RuntimeException("Appointment does not belong to this doctor");
            }

            boolean alreadyAdmitted = admissionRepository.findByAppointmentId(appointment.getId())
                    .stream()
                    .anyMatch(a -> "ADMITTED".equalsIgnoreCase(a.getStatus()));
            if (alreadyAdmitted) {
                throw new RuntimeException("An active admission already exists for this appointment");
            }
        }

        if (isEmergency) {
            if (admission.getReason() == null || admission.getReason().trim().isEmpty()) {
                throw new RuntimeException("Emergency admission reason is required");
            }
            admission.setAdmissionType("EMERGENCY");
        } else {
            boolean doctorRecommended = consultationRepository.findByAppointmentId(appointment.getId())
                    .map(Consultation::isAdmissionRecommended)
                    .orElse(false);
            if (!doctorRecommended) {
                throw new RuntimeException(
                        "Doctor has not recommended admission for this appointment. Use Emergency Admission only for urgent emergency cases.");
            }
            admission.setAdmissionType("RECOMMENDED");
        }

        if (admission.getAssignedNurse() != null && admission.getAssignedNurse().getId() != null) {
            User nurse = userRepository.findById(admission.getAssignedNurse().getId())
                    .filter(u -> "NURSE".equalsIgnoreCase(u.getRole()))
                    .orElseThrow(() -> new RuntimeException("Assigned nurse not found"));
            admission.setAssignedNurse(nurse);
        } else {
            admission.setAssignedNurse(null);
        }

        admission.setId(null);
        admission.setPatient(patient);
        admission.setDoctor(doctor);
        admission.setAppointment(appointment);
        admission.setDischargeRecommended(false);
        admission.setDischargeRecommendedAt(null);
        admission.setDischargeNotes(null);

        if (admission.getAdmissionDate() == null) {
            admission.setAdmissionDate(LocalDate.now());
        }
        admission.setStatus("ADMITTED");

        return admissionRepository.save(admission);
    }

    @Override
    public Admission assignNurseToAdmission(Long admissionId, Long nurseId) {
        Admission admission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new RuntimeException("Admission not found"));
        User nurse = userRepository.findById(nurseId)
                .filter(u -> "NURSE".equalsIgnoreCase(u.getRole()))
                .orElseThrow(() -> new RuntimeException("Nurse not found"));
        admission.setAssignedNurse(nurse);
        return enrichAdmission(admissionRepository.save(admission));
    }

    @Override
    public List<Admission> getAllAdmissions() {
        return enrichAdmissions(admissionRepository.findAll());
    }

    @Override
    public List<Consultation> getRecommendedAdmissions() {
        Set<Long> admittedAppointmentIds = admissionRepository.findAll().stream()
                .filter(a -> a.getAppointment() != null && a.getAppointment().getId() != null)
                .map(a -> a.getAppointment().getId())
                .collect(Collectors.toSet());

        return consultationRepository.findByAdmissionRecommendedTrue().stream()
                .filter(c -> c.getAppointment() != null
                        && !admittedAppointmentIds.contains(c.getAppointment().getId()))
                .toList();
    }

    @Override
    public List<Admission> getRecommendedDischarges() {
        Set<Long> dischargeAppointmentIds = consultationRepository.findByDischargeRecommendedTrue().stream()
                .filter(c -> c.getAppointment() != null && c.getAppointment().getId() != null)
                .map(c -> c.getAppointment().getId())
                .collect(Collectors.toSet());

        List<Admission> cleared = admissionRepository.findByStatus("ADMITTED").stream()
                .filter(a -> a.isDischargeRecommended()
                        || (a.getAppointment() != null
                                && dischargeAppointmentIds.contains(a.getAppointment().getId())))
                .toList();
        return enrichAdmissions(cleared);
    }

    @Override
    public List<User> getAvailableNurses() {
        return getActiveUsersByRole("NURSE");
    }

    @Override
    public List<User> getAvailableDoctors() {
        return getActiveUsersByRole("DOCTOR");
    }

    private List<User> getActiveUsersByRole(String role) {
        return userRepository.findByRole(role).stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(u.getStatus())
                        || "APPROVED".equalsIgnoreCase(u.getStatus()))
                .toList();
    }

    @Override
    @Transactional
    public Admission processDischarge(Long admissionId) {
        Admission admission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new RuntimeException("Admission not found"));

        if ("DISCHARGED".equalsIgnoreCase(admission.getStatus())) {
            throw new RuntimeException("Patient is already discharged for this admission");
        }

        boolean doctorCleared = isDischargeClearedByDoctor(admission);
        if (!doctorCleared) {
            throw new RuntimeException(
                    "Discharge blocked: Doctor must recommend discharge for this admission first.");
        }

        boolean summaryReady = dischargeSummaryRepository.existsByAdmissionId(admission.getId());
        if (!summaryReady) {
            throw new RuntimeException(
                    "Discharge blocked: Doctor must save a Discharge Summary before discharging the patient.");
        }

        String billingStatus = resolveBillingClearanceStatus(admission);
        if ("NO_BILL".equals(billingStatus)) {
            throw new RuntimeException(
                    "Discharge blocked: Generate and settle the Final Hospital Bill for this admission before discharging.");
        }
        if ("PENDING".equals(billingStatus)) {
            throw new RuntimeException(
                    "Discharge blocked: Complete pending Final Hospital Bill payment before discharging.");
        }

        admission.setStatus("DISCHARGED");
        if (admission.getDischargeDate() == null) {
            admission.setDischargeDate(LocalDate.now());
        }

        Bed bed = admission.getBed();
        if (bed != null) {
            bed.setStatus("AVAILABLE");
            bedRepository.save(bed);
        }

        return enrichAdmission(admissionRepository.save(admission));
    }

    // =========================================================
    // HOSPITAL BILLING
    // =========================================================

    @Override
    public HospitalBill createHospitalBill(HospitalBill hospitalBill) {
        double reg = nonNegative(hospitalBill.getRegistrationCharges(), "Registration charges");
        double con = nonNegative(hospitalBill.getConsultationCharges(), "Consultation charges");
        double lab = nonNegative(hospitalBill.getLaboratoryCharges(), "Laboratory charges");
        double adm = nonNegative(hospitalBill.getAdmissionCharges(), "Admission charges");
        double room = nonNegative(hospitalBill.getRoomCharges(), "Room charges");
        double surg = nonNegative(hospitalBill.getSurgeryCharges(), "Surgery charges");
        double other = nonNegative(hospitalBill.getOtherCharges(), "Other charges");

        double total = reg + con + lab + adm + room + surg + other;
        if (total <= 0) {
            throw new RuntimeException("Total bill amount must be greater than zero");
        }

        hospitalBill.setId(null);
        hospitalBill.setBillNumber(
                "BILL-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase()
        );
        hospitalBill.setBillDate(LocalDateTime.now());
        if (hospitalBill.getPaymentStatus() == null || hospitalBill.getPaymentStatus().isBlank()) {
            hospitalBill.setPaymentStatus("PENDING");
        } else {
            hospitalBill.setPaymentStatus(hospitalBill.getPaymentStatus().trim().toUpperCase());
        }

        if (hospitalBill.getPatient() != null && hospitalBill.getPatient().getId() != null) {
            User patient = userRepository.findById(hospitalBill.getPatient().getId())
                    .orElseThrow(() -> new RuntimeException("Patient not found"));
            hospitalBill.setPatient(patient);
        }

        if (hospitalBill.getAppointment() != null && hospitalBill.getAppointment().getId() != null) {
            Appointment appointment = appointmentRepository.findById(hospitalBill.getAppointment().getId())
                    .orElseThrow(() -> new RuntimeException("Appointment not found"));
            hospitalBill.setAppointment(appointment);

            if (appointment.getDoctor() != null) {
                User doctor = userRepository.findById(appointment.getDoctor().getId())
                        .orElseThrow(() -> new RuntimeException("Doctor not found"));
                hospitalBill.setDoctor(doctor);
            }
            if (hospitalBill.getPatient() == null && appointment.getPatient() != null) {
                hospitalBill.setPatient(appointment.getPatient());
            }
        }

        if (hospitalBill.getAdmission() != null && hospitalBill.getAdmission().getId() != null) {
            Admission admission = admissionRepository.findById(hospitalBill.getAdmission().getId())
                    .orElseThrow(() -> new RuntimeException("Admission not found"));
            hospitalBill.setAdmission(admission);
        }

        hospitalBill.setTotalAmount(total);
        return hospitalBillRepository.save(hospitalBill);
    }

    private double nonNegative(Double value, String label) {
        if (value == null) return 0.0;
        if (value < 0) {
            throw new RuntimeException(label + " cannot be negative");
        }
        return value;
    }

    @Override
    public HospitalBill getHospitalBill(Long billId) {
        return hospitalBillRepository.findById(billId)
                .orElseThrow(() -> new RuntimeException("Hospital bill not found"));
    }

    @Override
    public List<HospitalBill> getAllHospitalBills() {
        return hospitalBillRepository.findAll();
    }

    @Override
    public List<HospitalBill> getPatientHospitalBills(Long patientId) {
        return hospitalBillRepository.findByPatientId(patientId);
    }

    @Override
    public HospitalBill completeHospitalPayment(Long billId) {
        HospitalBill bill = getHospitalBill(billId);
        bill.setPaymentStatus("PAID");
        return hospitalBillRepository.save(bill);
    }

    @Override
    public HospitalBill completeFinalBilling(Long billId) {
        HospitalBill bill = getHospitalBill(billId);
        bill.setPaymentStatus("PAID");
        return hospitalBillRepository.save(bill);
    }

    private Appointment getAppointment(Long appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));
    }

    @Override
    public List<Admission> getPatientAdmissions(Long patientId) {
        return enrichAdmissions(admissionRepository.findByPatientId(patientId));
    }

    private boolean isDischargeClearedByDoctor(Admission admission) {
        if (admission.isDischargeRecommended()) {
            return true;
        }
        if (admission.getAppointment() != null && admission.getAppointment().getId() != null) {
            return consultationRepository.findByAppointmentId(admission.getAppointment().getId())
                    .map(Consultation::isDischargeRecommended)
                    .orElse(false);
        }
        return false;
    }

    private String resolveBillingClearanceStatus(Admission admission) {
        if (admission == null || admission.getId() == null) {
            return "NO_BILL";
        }
        List<HospitalBill> bills = hospitalBillRepository.findByAdmissionId(admission.getId());
        if (bills.isEmpty()) {
            return "NO_BILL";
        }
        boolean hasPending = bills.stream()
                .anyMatch(b -> !"PAID".equalsIgnoreCase(b.getPaymentStatus()));
        return hasPending ? "PENDING" : "PAID";
    }

    private Admission enrichAdmission(Admission admission) {
        if (admission == null) {
            return null;
        }
        if (admission.getId() != null) {
            admission.setDischargeSummaryReady(dischargeSummaryRepository.existsByAdmissionId(admission.getId()));
        }
        String billingStatus = resolveBillingClearanceStatus(admission);
        admission.setBillingClearanceStatus(billingStatus);
        admission.setFinalBillSettled("PAID".equals(billingStatus));
        if (!admission.isDischargeRecommended() && isDischargeClearedByDoctor(admission)) {
            admission.setDischargeRecommended(true);
        }
        if (admission.getAdmissionType() == null || admission.getAdmissionType().isBlank()) {
            admission.setAdmissionType("RECOMMENDED");
        }
        return admission;
    }

    private List<Admission> enrichAdmissions(List<Admission> admissions) {
        return admissions.stream().map(this::enrichAdmission).toList();
    }
}
