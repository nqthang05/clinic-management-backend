package com.example.projectIntern.doctor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AvailableDoctorResponseDTO {
    private Long id;
    private String fullName;
    private String specialty;
    private Integer experienceYears;
    private BigDecimal consultationFee;
}