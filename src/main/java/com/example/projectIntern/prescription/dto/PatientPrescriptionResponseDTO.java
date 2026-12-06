package com.example.projectIntern.prescription.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientPrescriptionResponseDTO {
    private Long id;
    private Long medicalRecordId;
    private String diagnosis;
    private String doctorName;
    private String instructions;
    private LocalDateTime createdAt;
    private List<PatientPrescriptionItemDTO> medicines;
}