package com.hospital.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.hospital.entity.NursingNote;

@Repository
public interface NursingNoteRepository extends JpaRepository<NursingNote, Long> {

    List<NursingNote> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    List<NursingNote> findByAdmissionIdOrderByCreatedAtDesc(Long admissionId);

    List<NursingNote> findByNurseIdOrderByCreatedAtDesc(Long nurseId);
}
