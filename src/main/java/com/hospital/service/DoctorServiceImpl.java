package com.hospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Consultation;
import com.hospital.entity.DischargeSummary;
import com.hospital.entity.DoctorAvailability;
import com.hospital.entity.LabTest;
import com.hospital.entity.NursingNote;
import com.hospital.entity.Prescription;
import com.hospital.entity.Surgery;
import com.hospital.entity.User;
import com.hospital.entity.Vital;
import com.hospital.repository.AdmissionRepository;
import com.hospital.repository.AppointmentRepository;
import com.hospital.repository.ConsultationRepository;
import com.hospital.repository.DischargeSummaryRepository;
import com.hospital.repository.DoctorAvailabilityRepository;
import com.hospital.repository.LabTestRepository;
import com.hospital.repository.NursingNoteRepository;
import com.hospital.repository.PrescriptionRepository;
import com.hospital.repository.SurgeryRepository;
import com.hospital.repository.UserRepository;
import com.hospital.repository.VitalRepository;

@Service
public class DoctorServiceImpl implements DoctorService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentRepository appointmentRepository;
    private final VitalRepository vitalRepository;
    private final ConsultationRepository consultationRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final LabTestRepository labTestRepository;
    private final UserRepository userRepository;
    private final AdmissionRepository admissionRepository;
    private final DoctorAvailabilityRepository doctorAvailabilityRepository;
    private final DischargeSummaryRepository dischargeSummaryRepository;
    private final NursingNoteRepository nursingNoteRepository;
    private final SurgeryRepository surgeryRepository;

    public DoctorServiceImpl(
            AppointmentRepository appointmentRepository,
            VitalRepository vitalRepository,
            ConsultationRepository consultationRepository,
            PrescriptionRepository prescriptionRepository,
            LabTestRepository labTestRepository,
            UserRepository userRepository,
            AdmissionRepository admissionRepository,
            DoctorAvailabilityRepository doctorAvailabilityRepository,
            DischargeSummaryRepository dischargeSummaryRepository,
            NursingNoteRepository nursingNoteRepository,
            SurgeryRepository surgeryRepository) {

        this.appointmentRepository = appointmentRepository;
        this.vitalRepository = vitalRepository;
        this.consultationRepository = consultationRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.labTestRepository = labTestRepository;
        this.userRepository = userRepository;
        this.admissionRepository = admissionRepository;
        this.doctorAvailabilityRepository = doctorAvailabilityRepository;
        this.dischargeSummaryRepository = dischargeSummaryRepository;
        this.nursingNoteRepository = nursingNoteRepository;
        this.surgeryRepository = surgeryRepository;
    }

    // =========================================================
    // APPOINTMENTS
    // =========================================================

    @Override
    public List<Appointment> getDoctorAppointments(Long doctorId) {
        return appointmentRepository.findByDoctorId(doctorId);
    }

    @Override
    public List<Appointment> getDoctorAppointmentsByStatus(Long doctorId, String status) {
        return appointmentRepository.findByDoctorIdAndStatus(doctorId, status);
    }

    // =========================================================
    // PATIENT DETAILS & NOTES
    // =========================================================

    @Override
    public User getPatientById(Long patientId) {
        User patient = userRepository.findById(patientId)
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        if (!"PATIENT".equalsIgnoreCase(patient.getRole())) {
            throw new RuntimeException("User is not a patient");
        }
        return patient;
    }

    @Override
    public List<Vital> getPatientVitals(Long patientId) {
        return vitalRepository.findByPatientId(patientId);
    }

    @Override
    public List<NursingNote> getPatientNursingNotes(Long patientId) {
        return nursingNoteRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
    }

    // =========================================================
    // CONSULTATION
    // =========================================================

    @Override
    @Transactional
    public Consultation createConsultation(Consultation consultation) {
        if (consultation.getAppointment() == null || consultation.getAppointment().getId() == null) {
            throw new RuntimeException("Appointment is required for consultation");
        }
        if (consultation.getDoctor() == null || consultation.getDoctor().getId() == null) {
            throw new RuntimeException("Doctor is required for consultation");
        }
        if (consultation.getPatient() == null || consultation.getPatient().getId() == null) {
            throw new RuntimeException("Patient is required for consultation");
        }

        Appointment appointment = appointmentRepository.findById(consultation.getAppointment().getId())
                .orElseThrow(() -> new RuntimeException("Appointment not found: " + consultation.getAppointment().getId()));
        User doctor = userRepository.findById(consultation.getDoctor().getId())
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
        User patient = userRepository.findById(consultation.getPatient().getId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        if (appointment.getPatient() == null || !appointment.getPatient().getId().equals(patient.getId())) {
            throw new RuntimeException("Appointment does not belong to this patient");
        }
        if (appointment.getDoctor() == null || !appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new RuntimeException("Appointment does not belong to this doctor");
        }

        if (vitalRepository.findTopByAppointmentIdOrderByIdDesc(appointment.getId()).isEmpty()) {
            throw new RuntimeException(
                    "Vitals are not available for this appointment yet. Please ask the nurse to record patient vitals before consultation.");
        }

        // Upsert by appointment so editing/re-submitting consultation works cleanly
        Consultation target = consultationRepository.findByAppointmentId(appointment.getId())
                .orElseGet(Consultation::new);

        target.setAppointment(appointment);
        target.setDoctor(doctor);
        target.setPatient(patient);
        target.setSymptoms(consultation.getSymptoms());
        target.setExamination(consultation.getExamination());
        target.setDiagnosis(consultation.getDiagnosis());
        target.setClinicalNotes(consultation.getClinicalNotes());
        target.setTreatmentPlan(consultation.getTreatmentPlan());
        target.setFollowUpInformation(consultation.getFollowUpInformation());
        target.setFollowUpDate(consultation.getFollowUpDate());

        // Map recommendation string if provided, otherwise keep explicit boolean flags
        String rec = consultation.getRecommendation();
        if (rec != null && !rec.isBlank()) {
            String upper = rec.trim().toUpperCase();
            target.setAdmissionRecommended("ADMISSION".equals(upper));
            target.setOperationRecommended("OPERATION".equals(upper));
            target.setDischargeRecommended("DISCHARGE".equals(upper));
        } else {
            target.setAdmissionRecommended(consultation.isAdmissionRecommended());
            target.setOperationRecommended(consultation.isOperationRecommended());
            target.setDischargeRecommended(consultation.isDischargeRecommended());
        }

        if (target.getConsultationDate() == null) {
            target.setConsultationDate(LocalDateTime.now());
        }

        Consultation saved = consultationRepository.save(target);

        if (saved.isOperationRecommended() && surgeryRepository.findByConsultationId(saved.getId()).isEmpty()) {
            createRecommendedSurgery(saved);
        }

        return saved;
    }

    private void createRecommendedSurgery(Consultation consultation) {
        Surgery surgery = new Surgery();
        surgery.setPatient(consultation.getPatient());
        surgery.setDoctor(consultation.getDoctor());
        surgery.setAppointment(consultation.getAppointment());
        surgery.setConsultation(consultation);
        String diag = consultation.getDiagnosis();
        surgery.setSurgeryName(
                (diag != null && !diag.isBlank())
                        ? "Surgery for " + diag.trim()
                        : "Recommended Surgical Procedure"
        );
        surgery.setSurgeryType("ELECTIVE");
        surgery.setPreOpNotes(consultation.getTreatmentPlan());
        surgery.setStatus("RECOMMENDED");
        surgery.setCreatedAt(LocalDateTime.now());
        List<Admission> active = admissionRepository.findByPatientIdAndStatus(
                consultation.getPatient().getId(), "ADMITTED");
        if (!active.isEmpty()) {
            surgery.setAdmission(active.get(0));
        }
        surgeryRepository.save(surgery);
    }

    @Override
    public Consultation getConsultationByAppointment(Long appointmentId) {
        return consultationRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new RuntimeException("Consultation not found"));
    }

    @Override
    public List<Consultation> getDoctorConsultations(Long doctorId) {
        return consultationRepository.findByDoctorId(doctorId);
    }

    @Override
    public List<Consultation> getPatientConsultations(Long patientId) {
        return consultationRepository.findByPatientId(patientId);
    }

    // =========================================================
    // PRESCRIPTIONS
    // =========================================================

    @Override
    public Prescription createPrescription(Prescription prescription) {
        if (prescription.getDoctor() == null || prescription.getDoctor().getId() == null) {
            throw new RuntimeException("Doctor ID is required");
        }
        if (prescription.getPatient() == null || prescription.getPatient().getId() == null) {
            throw new RuntimeException("Patient ID is required");
        }
        if (prescription.getMedicine() == null || prescription.getMedicine().isBlank()) {
            throw new RuntimeException("Medicine name is required");
        }
        if (prescription.getDosage() == null || prescription.getDosage().isBlank()) {
            throw new RuntimeException("Dosage is required");
        }

        User doctor = userRepository.findById(prescription.getDoctor().getId())
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
        User patient = userRepository.findById(prescription.getPatient().getId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        if (prescription.getConsultation() == null || prescription.getConsultation().getId() == null) {
            throw new RuntimeException("Please save consultation for this appointment before prescribing");
        }

        Consultation consultation = consultationRepository.findById(prescription.getConsultation().getId())
                .orElseThrow(() -> new RuntimeException("Consultation not found"));

        if (consultation.getPatient() == null || !consultation.getPatient().getId().equals(patient.getId())) {
            throw new RuntimeException("Consultation does not belong to this patient");
        }
        if (consultation.getDoctor() == null || !consultation.getDoctor().getId().equals(doctor.getId())) {
            throw new RuntimeException("Consultation does not belong to this doctor");
        }

        prescription.setId(null);
        prescription.setConsultation(consultation);
        prescription.setDoctor(doctor);
        prescription.setPatient(patient);
        prescription.setMedicine(prescription.getMedicine().trim());
        prescription.setDosage(prescription.getDosage().trim());
        if (prescription.getPrescriptionDate() == null) {
            prescription.setPrescriptionDate(LocalDate.now());
        }

        return prescriptionRepository.save(prescription);
    }

    @Override
    public List<Prescription> getPatientPrescriptions(Long patientId) {
        return prescriptionRepository.findByPatientId(patientId);
    }

    @Override
    public List<Prescription> getDoctorPrescriptions(Long doctorId) {
        return prescriptionRepository.findByDoctorId(doctorId);
    }

    // =========================================================
    // LAB
    // =========================================================

    @Override
    public LabTest orderLabTest(LabTest labTest) {
        if (labTest.getPatient() == null || labTest.getPatient().getId() == null) {
            throw new RuntimeException("Patient ID is required");
        }
        if (labTest.getDoctor() == null || labTest.getDoctor().getId() == null) {
            throw new RuntimeException("Doctor ID is required");
        }
        if (labTest.getAppointment() == null || labTest.getAppointment().getId() == null) {
            throw new RuntimeException("Appointment ID is required");
        }
        if (labTest.getTestName() == null || labTest.getTestName().isBlank()) {
            throw new RuntimeException("Test name is required");
        }
        if (labTest.getTestCategory() == null || labTest.getTestCategory().isBlank()) {
            throw new RuntimeException("Test category is required");
        }

        User patient = userRepository.findById(labTest.getPatient().getId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        User doctor = userRepository.findById(labTest.getDoctor().getId())
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
        Appointment appointment = appointmentRepository.findById(labTest.getAppointment().getId())
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        if (appointment.getPatient() == null || appointment.getPatient().getId() == null
                || !appointment.getPatient().getId().equals(patient.getId())) {
            throw new RuntimeException("Appointment does not belong to this patient");
        }
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null
                || !appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new RuntimeException("Appointment does not belong to this doctor");
        }

        labTest.setId(null);
        labTest.setPatient(patient);
        labTest.setDoctor(doctor);
        labTest.setAppointment(appointment);
        labTest.setTestName(labTest.getTestName().trim());
        labTest.setTestCategory(labTest.getTestCategory().trim().toUpperCase());
        if (labTest.getPriority() == null || labTest.getPriority().isBlank()) {
            labTest.setPriority("NORMAL");
        } else {
            labTest.setPriority(labTest.getPriority().trim().toUpperCase());
        }

        List<Admission> activeAdmissions =
                admissionRepository.findByPatientIdAndStatus(patient.getId(), "ADMITTED");
        labTest.setAdmission(activeAdmissions.isEmpty() ? null : activeAdmissions.get(0));

        labTest.setStatus("PENDING");
        labTest.setTestDate(null);
        labTest.setReportDate(null);

        return labTestRepository.save(labTest);
    }

    @Override
    public List<LabTest> getPatientLabTests(Long patientId) {
        return labTestRepository.findByPatientId(patientId);
    }

    @Override
    public List<LabTest> getDoctorLabTests(Long doctorId) {
        return labTestRepository.findByDoctorId(doctorId);
    }

    // =========================================================
    // RECOMMENDATIONS
    // =========================================================

    @Override
    public Consultation recommendAdmission(Long consultationId) {
        Consultation consultation = getConsultation(consultationId);
        consultation.setAdmissionRecommended(true);
        return consultationRepository.save(consultation);
    }

    @Override
    @Transactional
    public Consultation requestAdmission(Long doctorId, Map<String, Object> payload) {
        Object rawApptId = payload != null ? payload.get("appointmentId") : null;
        if (rawApptId == null || String.valueOf(rawApptId).isBlank()) {
            throw new RuntimeException("Appointment ID is required to recommend admission");
        }
        Long appointmentId = Long.parseLong(String.valueOf(rawApptId));
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        if (doctorId != null && (appointment.getDoctor() == null
                || !doctorId.equals(appointment.getDoctor().getId()))) {
            throw new RuntimeException("This appointment is not assigned to you");
        }

        boolean alreadyAdmitted = admissionRepository.findByAppointmentId(appointmentId).stream()
                .anyMatch(a -> "ADMITTED".equalsIgnoreCase(a.getStatus()));
        if (alreadyAdmitted) {
            throw new RuntimeException("Patient is already admitted for this appointment");
        }

        Consultation consultation = consultationRepository.findByAppointmentId(appointmentId)
                .orElse(null);

        if (consultation == null) {
            boolean hasVitals = !vitalRepository.findByAppointmentId(appointmentId).isEmpty();
            if (!hasVitals) {
                throw new RuntimeException(
                        "Vitals are not available for this appointment yet. Nurse must record vitals before recommending admission.");
            }
            consultation = new Consultation();
            consultation.setAppointment(appointment);
            consultation.setDoctor(appointment.getDoctor());
            consultation.setPatient(appointment.getPatient());
            consultation.setConsultationDate(LocalDateTime.now());
        }

        String diagnosis = payload != null ? str(payload.get("diagnosis")) : null;
        String reason = payload != null ? str(payload.get("reason")) : null;
        String notes = payload != null ? str(payload.get("notes")) : null;

        String effectiveReason = diagnosis != null ? diagnosis : reason;
        if (effectiveReason != null && (consultation.getDiagnosis() == null || consultation.getDiagnosis().isBlank())) {
            consultation.setDiagnosis(effectiveReason);
        }
        if (notes != null) {
            String existing = consultation.getTreatmentPlan();
            consultation.setTreatmentPlan(
                    existing == null || existing.isBlank() ? notes : existing + "\nAdmission Note: " + notes
            );
        } else if (effectiveReason != null && (consultation.getTreatmentPlan() == null || consultation.getTreatmentPlan().isBlank())) {
            consultation.setTreatmentPlan("Recommended Inpatient Admission: " + effectiveReason);
        }

        consultation.setAdmissionRecommended(true);
        return consultationRepository.save(consultation);
    }

    @Override
    @Transactional
    public Consultation recommendOperation(Long consultationId) {
        Consultation consultation = getConsultation(consultationId);
        consultation.setOperationRecommended(true);
        Consultation saved = consultationRepository.save(consultation);
        if (surgeryRepository.findByConsultationId(saved.getId()).isEmpty()) {
            createRecommendedSurgery(saved);
        }
        return saved;
    }

    @Override
    @Transactional
    public Consultation recommendDischarge(Long consultationId) {
        Consultation consultation = getConsultation(consultationId);
        consultation.setDischargeRecommended(true);
        Consultation saved = consultationRepository.save(consultation);

        if (saved.getAppointment() != null && saved.getAppointment().getId() != null) {
            List<Admission> linked = admissionRepository.findByAppointmentId(saved.getAppointment().getId());
            for (Admission adm : linked) {
                if ("ADMITTED".equalsIgnoreCase(adm.getStatus())) {
                    adm.setDischargeRecommended(true);
                    if (adm.getDischargeRecommendedAt() == null) {
                        adm.setDischargeRecommendedAt(LocalDateTime.now());
                    }
                    admissionRepository.save(adm);
                }
            }
        }
        return saved;
    }

    private Consultation getConsultation(Long consultationId) {
        return consultationRepository.findById(consultationId)
                .orElseThrow(() -> new RuntimeException("Consultation not found"));
    }

    // =========================================================
    // DISCHARGE SUMMARY & ADMISSIONS
    // =========================================================

    @Override
    @Transactional
    public DischargeSummary saveDischargeSummary(Long doctorId, Map<String, Object> payload) {
        User doctor = getDoctorById(doctorId);

        Object rawPatientId = payload.get("patientId");
        Object rawAdmissionId = payload.get("admissionId");

        Admission admission = null;
        if (rawAdmissionId != null && !String.valueOf(rawAdmissionId).isBlank()) {
            Long admissionId = Long.parseLong(String.valueOf(rawAdmissionId));
            admission = admissionRepository.findById(admissionId)
                    .orElseThrow(() -> new RuntimeException("Admission not found"));
        } else if (rawPatientId != null && !String.valueOf(rawPatientId).isBlank()) {
            Long patientId = Long.parseLong(String.valueOf(rawPatientId));
            List<Admission> active = admissionRepository.findByPatientIdAndStatus(patientId, "ADMITTED");
            if (!active.isEmpty()) {
                admission = active.get(0);
            } else {
                List<Admission> all = admissionRepository.findByPatientId(patientId);
                if (!all.isEmpty()) {
                    admission = all.get(all.size() - 1);
                }
            }
        }

        if (admission == null) {
            throw new RuntimeException("Admission record not found for discharge summary");
        }

        User patient = admission.getPatient();
        if (patient == null && rawPatientId != null && !String.valueOf(rawPatientId).isBlank()) {
            patient = getPatientById(Long.parseLong(String.valueOf(rawPatientId)));
        }

        DischargeSummary summary = dischargeSummaryRepository.findByAdmissionId(admission.getId())
                .orElseGet(DischargeSummary::new);

        summary.setAdmission(admission);
        summary.setPatient(patient);
        summary.setDoctor(doctor);

        String admissionDateStr = str(payload.get("admissionDate"));
        String dischargeDateStr = str(payload.get("dischargeDate"));
        summary.setAdmissionDate(
                admissionDateStr != null ? LocalDate.parse(admissionDateStr) : admission.getAdmissionDate()
        );
        summary.setDischargeDate(
                dischargeDateStr != null ? LocalDate.parse(dischargeDateStr) : LocalDate.now()
        );

        if (admission.getBed() != null) {
            summary.setWardName(admission.getBed().getWardName());
            summary.setRoomNumber(admission.getBed().getRoomNumber());
            summary.setBedNumber(admission.getBed().getBedNumber());
        }

        String diagnosis = str(payload.get("diagnosis"));
        String treatmentSummary = str(payload.get("treatmentSummary"));
        if (diagnosis == null || treatmentSummary == null) {
            throw new RuntimeException("Final diagnosis and treatment summary are required");
        }

        summary.setDiagnosis(diagnosis);
        summary.setTreatmentSummary(treatmentSummary);
        summary.setMedicines(str(payload.get("medicines")));

        String advice = str(payload.get("doctorAdvice"));
        if (advice == null) {
            advice = str(payload.get("advice"));
        }
        summary.setDoctorAdvice(advice);
        summary.setFollowUp(str(payload.get("followUp")));

        String remarks = str(payload.get("finalRemarks"));
        if (remarks == null) {
            remarks = str(payload.get("remarks"));
        }
        summary.setFinalRemarks(remarks);

        return dischargeSummaryRepository.save(summary);
    }

    @Override
    public List<Admission> getDoctorAdmissions(Long doctorId) {
        return enrichAdmissions(admissionRepository.findByDoctorId(doctorId));
    }

    @Override
    public Admission getDoctorAdmissionById(Long admissionId, Long doctorId) {
        Admission admission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new RuntimeException("Admission not found"));
        if (doctorId != null && admission.getDoctor() != null && admission.getDoctor().getId() != null
                && !admission.getDoctor().getId().equals(doctorId)) {
            throw new RuntimeException("This admission is assigned to another doctor");
        }
        return enrichAdmission(admission);
    }

    @Override
    public List<Consultation> getRecommendedAdmissions(Long doctorId) {
        Set<Long> admittedAppointmentIds = admissionRepository.findAll().stream()
                .filter(a -> a.getAppointment() != null && a.getAppointment().getId() != null)
                .map(a -> a.getAppointment().getId())
                .collect(Collectors.toSet());

        return consultationRepository.findByDoctorId(doctorId).stream()
                .filter(Consultation::isAdmissionRecommended)
                .filter(c -> c.getAppointment() != null
                        && !admittedAppointmentIds.contains(c.getAppointment().getId()))
                .toList();
    }

    @Override
    @Transactional
    public Admission recommendAdmissionDischarge(Long admissionId, Long doctorId, String notes) {
        Admission admission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new RuntimeException("Admission not found"));

        if (doctorId != null && admission.getDoctor() != null && admission.getDoctor().getId() != null
                && !admission.getDoctor().getId().equals(doctorId)) {
            throw new RuntimeException("This admission is assigned to another doctor");
        }
        if (!"ADMITTED".equalsIgnoreCase(admission.getStatus())) {
            throw new RuntimeException("Discharge can only be recommended for an active ADMITTED patient");
        }

        admission.setDischargeRecommended(true);
        admission.setDischargeRecommendedAt(LocalDateTime.now());
        if (notes != null && !notes.isBlank()) {
            admission.setDischargeNotes(notes.trim());
        }

        Admission saved = admissionRepository.save(admission);

        if (saved.getAppointment() != null && saved.getAppointment().getId() != null) {
            consultationRepository.findByAppointmentId(saved.getAppointment().getId())
                    .ifPresent(c -> {
                        if (!c.isDischargeRecommended()) {
                            c.setDischargeRecommended(true);
                            consultationRepository.save(c);
                        }
                    });
        }

        return enrichAdmission(saved);
    }

    @Override
    public List<DischargeSummary> getPatientDischargeSummaries(Long patientId) {
        return dischargeSummaryRepository.findByPatientIdOrderByDischargeDateDesc(patientId);
    }

    private Admission enrichAdmission(Admission admission) {
        if (admission == null) {
            return null;
        }
        if (admission.getId() != null) {
            admission.setDischargeSummaryReady(dischargeSummaryRepository.existsByAdmissionId(admission.getId()));
        }
        if (!admission.isDischargeRecommended()
                && admission.getAppointment() != null
                && admission.getAppointment().getId() != null) {
            boolean legacyCleared = consultationRepository.findByAppointmentId(admission.getAppointment().getId())
                    .map(Consultation::isDischargeRecommended)
                    .orElse(false);
            if (legacyCleared) {
                admission.setDischargeRecommended(true);
            }
        }
        if (admission.getAdmissionType() == null || admission.getAdmissionType().isBlank()) {
            admission.setAdmissionType("RECOMMENDED");
        }
        return admission;
    }

    private List<Admission> enrichAdmissions(List<Admission> admissions) {
        return admissions.stream().map(this::enrichAdmission).toList();
    }

    private String str(Object val) {
        if (val == null) return null;
        String s = String.valueOf(val).trim();
        return s.isEmpty() ? null : s;
    }

    // =========================================================
    // SPECIALIZATIONS
    // =========================================================

    @Override
    public List<String> getSpecializations() {
        return userRepository.findByRole("DOCTOR")
                .stream()
                .filter(user -> user.getStatus() != null
                        && (user.getStatus().equalsIgnoreCase("ACTIVE")
                            || user.getStatus().equalsIgnoreCase("APPROVED")))
                .map(User::getSpecialization)
                .filter(specialization -> specialization != null && !specialization.trim().isEmpty())
                .map(String::trim)
                .distinct()
                .sorted()
                .toList();
    }

    @Override
    public List<User> getDoctorsBySpecialization(String specialization) {
        return userRepository.findByRole("DOCTOR")
                .stream()
                .filter(user -> user.getStatus() != null
                        && (user.getStatus().equalsIgnoreCase("ACTIVE")
                            || user.getStatus().equalsIgnoreCase("APPROVED")))
                .filter(user -> user.getSpecialization() != null
                        && user.getSpecialization().equalsIgnoreCase(specialization))
                .toList();
    }

    @Override
    public User getDoctorById(Long doctorId) {
        return userRepository.findById(doctorId)
                .filter(user -> "DOCTOR".equalsIgnoreCase(user.getRole()))
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
    }

    // =========================================================
    // APPOINTMENT VERIFICATION
    // =========================================================

    @Override
    public Appointment verifyAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        appointment.setVerified(true);
        if (!"CANCELLED".equalsIgnoreCase(appointment.getStatus())
                && !"NO_SHOW".equalsIgnoreCase(appointment.getStatus())) {
            appointment.setStatus("COMPLETED");
        }
        return appointmentRepository.save(appointment);
    }

    @Override
    public List<Prescription> getPrescriptionsByAppointment(Long appointmentId) {
        Consultation consultation = consultationRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new RuntimeException("Consultation not found for appointment"));
        return prescriptionRepository.findByConsultationId(consultation.getId());
    }

    @Override
    public List<Vital> getVitalsByAppointment(Long appointmentId) {
        return vitalRepository.findByAppointmentId(appointmentId);
    }

    // =========================================================
    // DOCTOR AVAILABILITY & SLOT GENERATION
    // =========================================================

    @Override
    public DoctorAvailability addDoctorAvailability(Long doctorId, DoctorAvailability availability) {
        User doctor = getDoctorById(doctorId);

        if (availability.getDate() == null
                || availability.getStartTime() == null
                || availability.getEndTime() == null
                || availability.getSlotDuration() == null) {
            throw new RuntimeException("All availability fields are required");
        }
        if (availability.getDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Availability date cannot be in the past");
        }
        if (!availability.getStartTime().isBefore(availability.getEndTime())) {
            throw new RuntimeException("End time must be after start time");
        }
        if (availability.getSlotDuration() != 15 && availability.getSlotDuration() != 30
                && availability.getSlotDuration() != 45 && availability.getSlotDuration() != 60) {
            throw new RuntimeException("Invalid slot duration");
        }

        List<DoctorAvailability> existing =
                doctorAvailabilityRepository.findByDoctorIdAndDate(doctorId, availability.getDate());
        for (DoctorAvailability record : existing) {
            boolean overlaps = availability.getStartTime().isBefore(record.getEndTime())
                    && availability.getEndTime().isAfter(record.getStartTime());
            if (overlaps) {
                throw new RuntimeException("Availability already exists for this time range");
            }
        }

        availability.setId(null);
        availability.setDoctorId(doctor.getId());
        return doctorAvailabilityRepository.save(availability);
    }

    @Override
    public List<DoctorAvailability> getDoctorAvailability(Long doctorId) {
        getDoctorById(doctorId);
        return doctorAvailabilityRepository.findByDoctorId(doctorId);
    }

    @Override
    public void deleteDoctorAvailability(Long doctorId, Long availabilityId) {
        getDoctorById(doctorId);
        DoctorAvailability record = doctorAvailabilityRepository.findById(availabilityId)
                .orElseThrow(() -> new RuntimeException("Availability slot not found"));
        if (!record.getDoctorId().equals(doctorId)) {
            throw new RuntimeException("Availability does not belong to this doctor");
        }
        doctorAvailabilityRepository.delete(record);
    }

    @Override
    public Map<String, Object> getAvailableSlots(Long doctorId, LocalDate date) {
        getDoctorById(doctorId);
        if (date == null) {
            throw new RuntimeException("Date is required");
        }

        List<DoctorAvailability> windows = doctorAvailabilityRepository.findByDoctorIdAndDate(doctorId, date);
        List<Appointment> existingAppointments = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusNotIn(
                        doctorId, date, List.of("CANCELLED", "NO_SHOW")
                );

        Set<String> bookedTimes = existingAppointments.stream()
                .map(Appointment::getAppointmentTime)
                .filter(t -> t != null)
                .map(t -> t.format(TIME_FMT))
                .collect(Collectors.toSet());

        Set<String> availableSlots = new LinkedHashSet<>();
        boolean isToday = date.equals(LocalDate.now());
        LocalTime now = LocalTime.now();

        for (DoctorAvailability window : windows) {
            int step = window.getSlotDuration() != null && window.getSlotDuration() > 0
                    ? window.getSlotDuration()
                    : 30;
            LocalTime cursor = window.getStartTime();
            while (cursor != null && !cursor.plusMinutes(step).isAfter(window.getEndTime())) {
                String slotStr = cursor.format(TIME_FMT);
                boolean inPast = isToday && !cursor.isAfter(now);
                if (!inPast && !bookedTimes.contains(slotStr)) {
                    availableSlots.add(slotStr);
                }
                cursor = cursor.plusMinutes(step);
            }
        }

        List<String> sortedSlots = new ArrayList<>(availableSlots);
        sortedSlots.sort(String::compareTo);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("doctorId", doctorId);
        result.put("date", date.toString());
        result.put("hasAvailability", !windows.isEmpty());
        result.put("availableSlots", sortedSlots);
        result.put("bookedSlots", bookedTimes);
        result.put("windows", windows);
        return result;
    }
}
