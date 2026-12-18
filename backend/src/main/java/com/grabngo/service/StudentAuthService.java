package com.grabngo.service;

import com.grabngo.dto.AuthResponse;
import com.grabngo.dto.StudentLoginRequest;
import com.grabngo.dto.StudentProfileResponse;
import com.grabngo.dto.StudentRegisterRequest;
import com.grabngo.entity.Role;
import com.grabngo.entity.User;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.UserRepository;
import com.grabngo.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentAuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public StudentAuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public StudentProfileResponse register(StudentRegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password and confirm password do not match.");
        }

        String normalizedRegNo = request.registrationNumber().trim().toUpperCase();
        if (userRepository.existsByRegistrationNumberIgnoreCase(normalizedRegNo)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this registration number already exists.");
        }

        User student = new User();
        student.setRegistrationNumber(normalizedRegNo);
        student.setFullName(request.fullName().trim());
        student.setMobileNumber(request.mobileNumber().trim());
        student.setPasswordHash(passwordEncoder.encode(request.password()));
        student.setRole(Role.STUDENT);

        User saved = userRepository.save(student);
        return toProfileResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(StudentLoginRequest request) {
        String normalizedRegNo = request.registrationNumber().trim().toUpperCase();

        User user = userRepository.findByRegistrationNumberIgnoreCase(normalizedRegNo)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid registration number or password."));

        if (user.getRole() != Role.STUDENT || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid registration number or password.");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", toProfileResponse(user));
    }

    public static StudentProfileResponse toProfileResponse(User user) {
        return new StudentProfileResponse(
                user.getId(),
                user.getRegistrationNumber(),
                user.getFullName(),
                user.getMobileNumber(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
