package com.hospital.service;

import java.util.List;
import java.util.Map;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.NursingNote;
import com.hospital.entity.User;
import com.hospital.entity.Vital;

public interface NurseService {

    List<User> getPatients(Long nurseId);

    Vital recordVitals(Vital vital);

    List<Vital> getVitalsByAppointment(Long appointmentId);

    List<Vital> getPatientVitals(Long patientId);

    List<Appointment> getPatientAppointments(Long patientId);

    List<Appointment> getAllAppointments();

    List<Admission> getAdmittedPatients(Long nurseId);

    NursingNote addNursingNote(Map<String, Object> payload);

    List<NursingNote> getPatientNursingNotes(Long patientId);
}
