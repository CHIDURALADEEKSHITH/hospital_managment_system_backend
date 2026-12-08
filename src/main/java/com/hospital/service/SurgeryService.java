package com.hospital.service;

import java.util.List;
import java.util.Map;

import com.hospital.entity.Surgery;

public interface SurgeryService {

    List<Surgery> getAllSurgeries();

    List<Surgery> getDoctorSurgeries(Long doctorId);

    List<Surgery> getPatientSurgeries(Long patientId);

    Surgery createSurgery(Surgery surgery);

    Surgery updateSurgery(Long surgeryId, Map<String, Object> updates);

    Surgery scheduleSurgery(Long surgeryId, Map<String, Object> payload);
}
