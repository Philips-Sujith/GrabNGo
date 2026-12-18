package com.grabngo.service;

import com.grabngo.dto.AuthDtos.*;
import com.grabngo.entity.Admin;
import com.grabngo.entity.Role;
import com.grabngo.entity.User;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.AdminRepository;
import com.grabngo.repository.UserRepository;
import com.grabngo.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper mapper;

    public AuthService(
            UserRepository userRepository,
            AdminRepository adminRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            DtoMapper mapper) {
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AuthResponse studentLogin(LoginRequest request) {
        String identifier = request.resolveIdentifier();
        if (identifier.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST",
                    "Email or registration number is required");
        }

        User user = identifier.contains("@")
                ? userRepository.findByEmail(identifier.toLowerCase()).orElse(null)
                : userRepository.findByRegistrationNumberIgnoreCase(identifier.toUpperCase()).orElse(null);

        if (user == null || user.getRole() != Role.STUDENT || !user.isActive()
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Invalid email/registration number or password");
        }

        String token = jwtService.generateStudentToken(user);
        return new AuthResponse(token, mapper.toUserProfile(user));
    }

    @Transactional
    public AuthResponse registerStudent(RegisterRequest request) {
        if (request.confirmPassword() != null && !request.password().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH",
                    "Password and confirm password do not match");
        }

        String regNo = request.registrationNumber().trim().toUpperCase();
        String email = request.email() != null && !request.email().isBlank()
                ? request.email().trim().toLowerCase()
                : regNo.toLowerCase() + "@student.grabngo.edu";

        if (userRepository.existsByRegistrationNumberIgnoreCase(regNo)) {
            throw new ApiException(HttpStatus.CONFLICT, "REG_NO_EXISTS",
                    "Registration number is already registered");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email is already registered");
        }

        User user = User.builder()
                .registrationNumber(regNo)
                .name(request.name().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.STUDENT)
                .phone(request.phone() != null ? request.phone().trim() : null)
                .active(true)
                .build();

        User saved = userRepository.save(user);
        String token = jwtService.generateStudentToken(saved);
        return new AuthResponse(token, mapper.toUserProfile(saved));
    }

    @Transactional(readOnly = true)
    public AdminAuthResponse adminLogin(AdminLoginRequest request) {
        String adminId = request.adminUniqueId().trim();
        Admin admin = adminRepository.findByAdminUniqueIdAndActiveTrue(adminId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Invalid admin ID or password"));

        if (!passwordEncoder.matches(request.password(), admin.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Invalid admin ID or password");
        }

        String token = jwtService.generateAdminToken(admin);
        return new AdminAuthResponse(token, Role.ADMIN.name(), admin.getAdminUniqueId(), admin.getName());
    }

    @Transactional(readOnly = true)
    public UserProfileDto getStudentProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student account not found"));
        return mapper.toUserProfile(user);
    }

    @Transactional
    public UserProfileDto updateStudentProfile(Long userId, StudentProfileUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "STUDENT_NOT_FOUND", "Student account not found"));

        user.setName(request.fullName().trim());
        user.setPhone(request.mobileNumber().trim());

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null || request.currentPassword().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "CURRENT_PASSWORD_REQUIRED",
                        "Current password is required to set a new password");
            }
            if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD",
                        "Current password is incorrect");
            }
            if (request.newPassword().length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_TOO_SHORT",
                        "New password must be at least 6 characters long");
            }
            if (!request.newPassword().equals(request.confirmNewPassword())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH",
                        "New password and confirmation do not match");
            }
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }

        return mapper.toUserProfile(userRepository.save(user));
    }
}
