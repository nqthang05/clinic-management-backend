package com.example.projectIntern.auth.service;

import com.example.projectIntern.auth.dto.AuthRequestDTO;
import com.example.projectIntern.auth.dto.AuthResponseDTO;
import com.example.projectIntern.auth.dto.PatientRegisterRequestDTO;
import com.example.projectIntern.auth.dto.PatientRegisterResponseDTO;
import com.example.projectIntern.common.exception.AppException;
import com.example.projectIntern.common.exception.ErrorCode;
import com.example.projectIntern.patient.entity.Patient;
import com.example.projectIntern.patient.repository.PatientRepository;
import com.example.projectIntern.security.JwtService;
import com.example.projectIntern.user.entity.Role;
import com.example.projectIntern.user.entity.User;
import com.example.projectIntern.user.repository.RoleRepository;
import com.example.projectIntern.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RoleRepository roleRepository;
    private final PatientRepository patientRepository;

    public AuthResponseDTO login(AuthRequestDTO request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (Exception e) {
            throw new RuntimeException("Sai tài khoản hoặc mật khẩu");
        }

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        String jwtToken = jwtService.generateToken(user);

        return AuthResponseDTO.builder()
                .token(jwtToken)
                .type("Bearer")
                .username(user.getUsername())
                .role(user.getRole().getName())
                .build();
    }

    @Transactional
    public PatientRegisterResponseDTO registerPatient(PatientRegisterRequestDTO request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Tên đăng nhập đã tồn tại!");
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()
                && userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email đã được sử dụng!");
        }

        // 1. Kiểm tra SĐT đã được liên kết với tài khoản đăng nhập nào chưa
        if (patientRepository.existsByPhoneAndUserIsNotNull(request.getPhone())) {
            throw new RuntimeException("Số điện thoại này đã được liên kết với một tài khoản khác!");
        }

        Role patientRole = roleRepository.findByName("ROLE_PATIENT")
                .orElseThrow(() -> new RuntimeException("Không tìm thấy quyền ROLE_PATIENT trong hệ thống"));

        // 2. Lấy tối đa 1 hồ sơ khám cũ chưa có tài khoản (kể cả khi DB có nhiều dòng trùng SĐT)
        Patient existingPatient = patientRepository
                .findFirstByPhoneAndUserIsNullOrderByIdDesc(request.getPhone())
                .orElse(null);

        User newUser = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .isActive(true)
                .role(patientRole)
                .build();
        User savedUser = userRepository.save(newUser);

        Patient patient;
        boolean isLinkedOldRecord = false;

        if (existingPatient != null) {
            patient = existingPatient;
            patient.setUser(savedUser);
            if (request.getDob() != null) patient.setDob(request.getDob());
            if (request.getGender() != null) patient.setGender(request.getGender());
            if (request.getAddress() != null) patient.setAddress(request.getAddress());
            if (request.getEmergencyContact() != null) patient.setEmergencyContact(request.getEmergencyContact());
            isLinkedOldRecord = true;
        } else {
            patient = new Patient();
            patient.setUser(savedUser);
            patient.setFullName(request.getFullName());
            patient.setPhone(request.getPhone());
            patient.setDob(request.getDob());
            patient.setGender(request.getGender());
            patient.setAddress(request.getAddress());
            patient.setEmergencyContact(request.getEmergencyContact());
        }
        Patient savedPatient = patientRepository.save(patient);

        return PatientRegisterResponseDTO.builder()
                .userId(savedUser.getId())
                .patientId(savedPatient.getId())
                .username(savedUser.getUsername())
                .fullName(savedUser.getFullName())
                .role(patientRole.getName())
                .message(isLinkedOldRecord
                        ? "Đăng ký thành công và đã đồng bộ hồ sơ khám cũ của bạn!"
                        : "Đăng ký tài khoản bệnh nhân thành công!")
                .build();
    }
}