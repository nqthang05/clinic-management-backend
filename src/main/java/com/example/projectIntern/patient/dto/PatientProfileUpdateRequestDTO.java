package com.example.projectIntern.patient.dto;

import com.example.projectIntern.common.enums.Gender;
import lombok.Data;
import java.time.LocalDate;

@Data
public class PatientProfileUpdateRequestDTO {
    private String fullName;
    private String phone;
    private LocalDate dob;
    private Gender gender;
    private String address;
    private String emergencyContact;
}