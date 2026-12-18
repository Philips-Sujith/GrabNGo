package com.grabngo.repository;

import com.grabngo.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByRegistrationNumberAndActiveTrue(String registrationNumber);
    Optional<Student> findByRegistrationNumberIgnoreCaseAndActiveTrue(String registrationNumber);
    Optional<Student> findByEmailIgnoreCaseAndActiveTrue(String email);
    Optional<Student> findByRegistrationNumber(String registrationNumber);
    Optional<Student> findByRegistrationNumberIgnoreCase(String registrationNumber);
    boolean existsByRegistrationNumber(String registrationNumber);
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
    boolean existsByEmailIgnoreCase(String email);
}
