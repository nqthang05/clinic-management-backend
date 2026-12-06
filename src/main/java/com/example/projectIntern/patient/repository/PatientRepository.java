package com.example.projectIntern.patient.repository;

import com.example.projectIntern.patient.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {
    boolean existsByUserId(Long userId);

    @Query("SELECT p FROM Patient p WHERE LOWER(p.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR p.phone LIKE CONCAT('%', :keyword, '%')")
    List<Patient> searchPatients(@Param("keyword") String keyword);

    Optional<Patient> findByUserUsername(String username);
    Optional<Patient> findByPhone(String phone);

    // Kiểm tra SĐT đã gắn với tài khoản User nào chưa
    boolean existsByPhoneAndUserIsNotNull(String phone);

    // Lấy 1 hồ sơ khám cũ mới nhất chưa gắn tài khoản (tránh lỗi NonUniqueResultException khi trùng SĐT)
    Optional<Patient> findFirstByPhoneAndUserIsNullOrderByIdDesc(String phone);
}