package com.hospital.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "admissions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Admission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Patient
    @ManyToOne
    @JoinColumn(name = "patient_id")
    private User patient;

    // Doctor
    @ManyToOne
    @JoinColumn(name = "doctor_id")
    private User doctor;

    // Appointment related to this admission
    @ManyToOne
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    // Bed assigned to patient
    @ManyToOne
    @JoinColumn(name = "bed_id")
    private Bed bed;

    // Nurse assigned to admitted patient
    @ManyToOne
    @JoinColumn(name = "assigned_nurse_id")
    private User assignedNurse;

    private LocalDate admissionDate;

    private LocalDate dischargeDate;

    private String reason;

    private String status;

    // RECOMMENDED or EMERGENCY
    private String admissionType;

    private String recommendedWard;

    private boolean dischargeRecommended;

    private LocalDateTime dischargeRecommendedAt;

    @Column(length = 1000)
    private String dischargeNotes;

    @Transient
    private boolean dischargeSummaryReady;

    @Transient
    private boolean finalBillSettled;

    @Transient
    private String billingClearanceStatus;
}