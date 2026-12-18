package com.grabngo.service;

import com.grabngo.dto.AdminDtos.AdminProfileResponse;
import com.grabngo.dto.AdminDtos.ChangePasswordRequest;
import com.grabngo.dto.AdminDtos.UpdateAdminProfileRequest;
import com.grabngo.entity.Admin;
import com.grabngo.exception.ApiException;
import com.grabngo.repository.AdminRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(AdminRepository adminRepository, PasswordEncoder passwordEncoder) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AdminProfileResponse getProfile(String adminUniqueId) {
        return toResponse(findActiveAdmin(adminUniqueId));
    }

    @Transactional
    public AdminProfileResponse updateProfile(String adminUniqueId, UpdateAdminProfileRequest request) {
        Admin admin = findActiveAdmin(adminUniqueId);
        admin.setName(request.name().trim());
        admin.setMobileNumber(request.mobileNumber() != null && !request.mobileNumber().isBlank()
                ? request.mobileNumber().trim() : null);
        return toResponse(adminRepository.save(admin));
    }

    @Transactional
    public void changePassword(String adminUniqueId, ChangePasswordRequest request) {
        Admin admin = findActiveAdmin(adminUniqueId);
        if (!passwordEncoder.matches(request.currentPassword(), admin.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SAME_PASSWORD",
                    "New password must be different from current password");
        }
        admin.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        adminRepository.save(admin);
    }

    private Admin findActiveAdmin(String adminUniqueId) {
        return adminRepository.findByAdminUniqueIdAndActiveTrue(adminUniqueId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ADMIN_NOT_FOUND", "Admin profile not found"));
    }

    private AdminProfileResponse toResponse(Admin admin) {
        return new AdminProfileResponse(
                admin.getId(),
                admin.getAdminUniqueId(),
                admin.getName(),
                admin.getMobileNumber(),
                admin.isActive(),
                admin.getCreatedAt(),
                admin.getUpdatedAt()
        );
    }
}
