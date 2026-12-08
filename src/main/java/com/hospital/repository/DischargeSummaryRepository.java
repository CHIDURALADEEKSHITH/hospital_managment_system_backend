package com.hospital.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.hospital.entity.DischargeSummary;

@Repository
public interface DischargeSummaryRepository
        extends JpaRepository<DischargeSummary, Long> {

    Optional<DischargeSummary> findByAdmissionId(Long admissionId);

    Optional<DischargeSummary> findByPatientId(Long patientId);

    List<DischargeSummary> findByPatientIdOrderByDischargeDateDesc(Long patientId);

    List<DischargeSummary> findByDoctorIdOrderByDischargeDateDesc(Long doctorId);

    boolean existsByAdmissionId(Long admissionId);
}