package com.grabngo.service;

import com.grabngo.dto.AuthDtos.AdminLoginRequest;
import com.grabngo.dto.AuthDtos.AuthResponse;
import com.grabngo.dto.AuthDtos.StudentLoginRequest;
import com.grabngo.entity.Admin;
import com.grabngo.entity.Student;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.AdminRepository;
import com.grabngo.repository.StudentRepository;
import com.grabngo.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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
        return new AuthResponse(token, "ADMIN", admin.getAdminUniqueId(), admin.getName(), admin.getMobileNumber());
    }

    public AuthResponse studentLogin(StudentLoginRequest request) {
        Student student = studentRepository.findByRegistrationNumberAndActiveTrue(request.registrationNumber().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid registration number or password"));

        if (!passwordEncoder.matches(request.password(), student.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid registration number or password");
        }

        String token = jwtService.generateToken(
                student.getRegistrationNumber(), "STUDENT", student.getId(), student.getName());
        return new AuthResponse(token, "STUDENT", student.getRegistrationNumber(), student.getName(), student.getMobileNumber());
    }
}
