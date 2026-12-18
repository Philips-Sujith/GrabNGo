package com.grabngo.service;

import com.grabngo.dto.AuthDtos.AdminLoginRequest;
import com.grabngo.dto.AuthDtos.AuthResponse;
import com.grabngo.dto.AuthDtos.StudentLoginRequest;
import com.grabngo.dto.AuthDtos.StudentRegisterRequest;
import com.grabngo.entity.Admin;
import com.grabngo.entity.Student;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.AdminRepository;
import com.grabngo.repository.StudentRepository;
import com.grabngo.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AdminRepository adminRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AdminRepository adminRepository,
                       StudentRepository studentRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.adminRepository = adminRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /**
     * Authenticates strictly against the admins table.
     * Student credentials can never authenticate through this method.
     */
    public AuthResponse adminLogin(AdminLoginRequest request) {
        Admin admin = adminRepository.findByAdminUniqueIdAndActiveTrue(request.adminUniqueId().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Admin ID or password"));

        if (!passwordEncoder.matches(request.password(), admin.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Admin ID or password");
        }

        String token = jwtService.generateToken(admin.getAdminUniqueId(), "ADMIN", admin.getId(), admin.getName());
        return new AuthResponse(
                token, "ADMIN", admin.getAdminUniqueId(), admin.getName(), admin.getMobileNumber(), null, admin.getCreatedAt());
    }

    /**
     * Authenticates strictly against the students table.
     * Supports login by registration number (primary) or registered email.
     */
    public AuthResponse studentLogin(StudentLoginRequest request) {
        String identifier = request.registrationNumber() != null && !request.registrationNumber().isBlank()
                ? request.registrationNumber().trim()
                : (request.email() != null ? request.email().trim() : "");

        if (identifier.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Registration number is required");
        }

        Student student = studentRepository.findByRegistrationNumberIgnoreCaseAndActiveTrue(identifier)
                .or(() -> studentRepository.findByEmailIgnoreCaseAndActiveTrue(identifier))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid registration number or password"));

        if (!passwordEncoder.matches(request.password(), student.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid registration number or password");
        }

        String token = jwtService.generateToken(
                student.getRegistrationNumber(), "STUDENT", student.getId(), student.getName());
        return toStudentAuthResponse(token, student);
    }

    @Transactional
    public AuthResponse studentRegister(StudentRegisterRequest request) {
        String resolvedName = request.fullName() != null && !request.fullName().isBlank()
                ? request.fullName().trim()
                : (request.name() != null ? request.name().trim() : "");

        if (resolvedName.length() < 2 || resolvedName.length() > 120) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Full name must be between 2 and 120 characters");
        }

        if (request.confirmPassword() != null && !request.password().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password and confirm password do not match");
        }

        String normalizedRegNo = request.registrationNumber().trim().toUpperCase();
        if (studentRepository.existsByRegistrationNumberIgnoreCase(normalizedRegNo)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this registration number already exists");
        }

        String normalizedEmail = null;
        if (request.email() != null && !request.email().isBlank()) {
            normalizedEmail = request.email().trim().toLowerCase();
            if (studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
                throw new ApiException(HttpStatus.CONFLICT, "This email address is already registered");
            }
        }

        Student student = new Student();
        student.setRegistrationNumber(normalizedRegNo);
        student.setName(resolvedName);
        student.setEmail(normalizedEmail);
        student.setMobileNumber(request.mobileNumber().trim());
        student.setPasswordHash(passwordEncoder.encode(request.password()));
        student.setActive(true);

        Student saved = studentRepository.save(student);
        String token = jwtService.generateToken(
                saved.getRegistrationNumber(), "STUDENT", saved.getId(), saved.getName());
        return toStudentAuthResponse(token, saved);
    }

    public AuthResponse getCurrentUserProfile(String subject, String role) {
        if ("ADMIN".equals(role)) {
            Admin admin = adminRepository.findByAdminUniqueIdAndActiveTrue(subject)
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Admin account not found"));
            return new AuthResponse(
                    null, "ADMIN", admin.getAdminUniqueId(), admin.getName(), admin.getMobileNumber(), null, admin.getCreatedAt());
        }
        Student student = studentRepository.findByRegistrationNumberIgnoreCaseAndActiveTrue(subject)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Student account not found"));
        return toStudentAuthResponse(null, student);
    }

    private AuthResponse toStudentAuthResponse(String token, Student student) {
        return new AuthResponse(
                token,
                "STUDENT",
                student.getRegistrationNumber(),
                student.getName(),
                student.getMobileNumber(),
                student.getEmail(),
                student.getCreatedAt()
        );
    }
}
