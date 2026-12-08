package com.hospital.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.hospital.entity.Surgery;

@Repository
public interface SurgeryRepository extends JpaRepository<Surgery, Long> {

    List<Surgery> findAllByOrderByCreatedAtDesc();

    List<Surgery> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    List<Surgery> findByDoctorIdOrderByCreatedAtDesc(Long doctorId);

    List<Surgery> findByAppointmentId(Long appointmentId);

    Optional<Surgery> findByConsultationId(Long consultationId);

    List<Surgery> findByStatus(String status);
}
