package com.example.projectIntern.prescription.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientPrescriptionItemDTO {
    private String medicineName;
    private String unit;
    private Integer quantity;
    private String dosage;
    private Integer durationDays;
    private BigDecimal unitPrice;
}