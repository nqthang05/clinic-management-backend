package com.example.projectIntern.user.dto;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Builder
public class MyProfileResponseDTO {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String roleName;

    // Thông tin bổ sung nếu là ROLE_DOCTOR
    private Long doctorId;
    private String specialty;
    private Integer experienceYears;
    private BigDecimal consultationFee;
}