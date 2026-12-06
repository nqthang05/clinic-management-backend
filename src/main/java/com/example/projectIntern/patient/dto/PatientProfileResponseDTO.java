package com.example.projectIntern.patient.dto;

import com.example.projectIntern.common.enums.Gender;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatientProfileResponseDTO {
    private Long patientId;
    private String username;
    private String email;
    private String fullName;
    private String phone;
    private LocalDate dob;
    private Gender gender;
    private String address;
    private String emergencyContact;
}