package com.hospital.service;

import java.util.List;
import java.util.Map;
import com.hospital.entity.User;

public interface AuthService {

    User registerPatient(User user);

    User registerWalkInPatient(User user);

    User registerStaff(User user);

    String login(String email, String password);

    User findUserByLoginValue(String loginValue);

    List<User> getAllUsers();

    User updatePatientProfile(
            String loggedInEmail,
            String fullName,
            String email,
            String oldPassword,
            String newPassword,
            String confirmNewPassword
    );

    User getProfileByEmail(String loggedInEmail);

    User updateStaffProfile(String loggedInEmail, Map<String, Object> payload);
}
