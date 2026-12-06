package com.example.projectIntern.medicalrecord.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientMedicalRecordResponseDTO {
    private Long id;
    private Long appointmentId;
    private LocalDate appointmentDate;
    private String doctorName;
    private String specialty;
    private String diagnosis;
    private String notes;
    private LocalDateTime createdAt;
}