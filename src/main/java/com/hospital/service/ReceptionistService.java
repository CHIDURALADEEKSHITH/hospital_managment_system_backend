package com.hospital.service;

import java.util.List;

import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Consultation;
import com.hospital.entity.HospitalBill;
import com.hospital.entity.User;

public interface ReceptionistService {

    Appointment getAppointmentByAppointmentId(String appointmentId);

    List<Appointment> getAllAppointments();

    Appointment confirmAppointment(Long appointmentId);

    Appointment cancelAppointment(Long appointmentId);

    Appointment checkInAppointment(Long appointmentId);

    Appointment markNoShow(Long appointmentId);

    Appointment createAppointment(Appointment appointment);

    User registerWalkInPatient(User user);

    User getPatientById(Long patientId);

    User searchPatientByUhid(String uhid);

    User searchPatientByMobile(String mobile);

    List<User> searchPatientsByName(String name);

    User searchPatientByName(String name);

    Admission createAdmission(Admission admission);

    Admission assignNurseToAdmission(Long admissionId, Long nurseId);

    List<Admission> getAllAdmissions();

    List<Consultation> getRecommendedAdmissions();

    List<Admission> getRecommendedDischarges();

    List<User> getAvailableNurses();

    List<User> getAvailableDoctors();

    HospitalBill createHospitalBill(HospitalBill hospitalBill);

    HospitalBill getHospitalBill(Long billId);

    List<HospitalBill> getAllHospitalBills();

    List<HospitalBill> getPatientHospitalBills(Long patientId);

    HospitalBill completeHospitalPayment(Long billId);

    HospitalBill completeFinalBilling(Long billId);

    Admission processDischarge(Long admissionId);

    List<Admission> getPatientAdmissions(Long patientId);
}
