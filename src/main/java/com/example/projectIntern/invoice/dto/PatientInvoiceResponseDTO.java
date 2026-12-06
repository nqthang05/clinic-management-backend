package com.example.projectIntern.invoice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientInvoiceResponseDTO {
    private Long id;
    private Long appointmentId;
    private LocalDate appointmentDate;
    private BigDecimal consultationFee;
    private BigDecimal medicineFee;
    private BigDecimal totalAmount;
    private String status;
    private String paymentMethod;
    private LocalDateTime paidAt;
}