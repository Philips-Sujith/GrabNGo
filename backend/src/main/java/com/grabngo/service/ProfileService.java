package com.grabngo.service;

import com.grabngo.dto.ProfileDtos.AdminProfileResponse;
import com.grabngo.dto.ProfileDtos.ChangePasswordRequest;
import com.grabngo.dto.ProfileDtos.UpdateAdminProfileRequest;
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
        Admin admin = findActiveAdmin(adminUniqueId);
        return toResponse(admin);
    }

    @Transactional
    public AdminProfileResponse updateProfile(String adminUniqueId, UpdateAdminProfileRequest request) {
        Admin admin = findActiveAdmin(adminUniqueId);
        admin.setName(request.name().trim());
        admin.setMobileNumber(request.mobileNumber() != null && !request.mobileNumber().isBlank()
                ? request.mobileNumber().trim() : null);
        // adminUniqueId is strictly non-editable
        return toResponse(adminRepository.save(admin));
    }

    @Transactional
    public void changePassword(String adminUniqueId, ChangePasswordRequest request) {
        Admin admin = findActiveAdmin(adminUniqueId);
        if (!passwordEncoder.matches(request.currentPassword(), admin.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be different from current password");
        }
        admin.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        adminRepository.save(admin);
    }

    private Admin findActiveAdmin(String adminUniqueId) {
        return adminRepository.findByAdminUniqueIdAndActiveTrue(adminUniqueId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Admin profile not found"));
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
