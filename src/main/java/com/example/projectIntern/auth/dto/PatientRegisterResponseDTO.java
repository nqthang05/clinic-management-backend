package com.example.projectIntern.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientRegisterResponseDTO {
    private Long userId;
    private Long patientId;
    private String username;
    private String fullName;
    private String role;
    private String message;
}