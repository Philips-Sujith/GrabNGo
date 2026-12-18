package com.grabngo.repository;

import com.grabngo.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {
    Optional<Admin> findByAdminUniqueIdAndActiveTrue(String adminUniqueId);
    Optional<Admin> findByAdminUniqueId(String adminUniqueId);
    boolean existsByAdminUniqueId(String adminUniqueId);
}
