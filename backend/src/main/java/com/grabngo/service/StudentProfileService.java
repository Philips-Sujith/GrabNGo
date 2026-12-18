package com.grabngo.service;

import com.grabngo.dto.StudentProfileResponse;
import com.grabngo.dto.StudentProfileUpdateRequest;
import com.grabngo.entity.User;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public StudentProfileService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(Long studentId) {
        User student = findStudentOrThrow(studentId);
        return StudentAuthService.toProfileResponse(student);
    }

    @Transactional
    public StudentProfileResponse updateProfile(Long studentId, StudentProfileUpdateRequest request) {
        User student = findStudentOrThrow(studentId);

        student.setFullName(request.fullName().trim());
        student.setMobileNumber(request.mobileNumber().trim());

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null || request.currentPassword().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is required to set a new password.");
            }
            if (!passwordEncoder.matches(request.currentPassword(), student.getPasswordHash())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
            }
            if (request.newPassword().length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters long.");
            }
            if (!request.newPassword().equals(request.confirmNewPassword())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "New password and confirmation do not match.");
            }
            student.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }

        User updated = userRepository.save(student);
        return StudentAuthService.toProfileResponse(updated);
    }

    private User findStudentOrThrow(Long studentId) {
        return userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student account not found."));
    }
}
