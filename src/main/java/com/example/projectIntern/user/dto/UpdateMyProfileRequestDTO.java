package com.example.projectIntern.user.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class UpdateMyProfileRequestDTO {
    private String fullName;
    private String email;
    private String phone;

    // Cho phép Bác sĩ tự cập nhật chuyên môn
    private String specialty;
    private Integer experienceYears;
    private BigDecimal consultationFee;
}