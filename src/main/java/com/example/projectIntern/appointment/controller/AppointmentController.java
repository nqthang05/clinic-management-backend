package com.example.projectIntern.appointment.controller;

import com.example.projectIntern.appointment.dto.*;
import com.example.projectIntern.appointment.service.AppointmentService;
import com.example.projectIntern.common.response.ApiResponse;
import com.example.projectIntern.common.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {
    private final AppointmentService service;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_RECEPTIONIST')")
    public ApiResponse<List<AppointmentResponseDTO>> getAll() {
        return ApiResponse.<List<AppointmentResponseDTO>>builder().result(service.getAllAppointments()).build();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_DOCTOR', 'ROLE_RECEPTIONIST')")
    public ApiResponse<AppointmentResponseDTO> getById(@PathVariable Long id) {
        return ApiResponse.<AppointmentResponseDTO>builder().result(service.getAppointmentById(id)).build();
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_RECEPTIONIST')")
    public ApiResponse<AppointmentResponseDTO> create(@Valid @RequestBody AppointmentRequestDTO requestDTO) {
        return ApiResponse.<AppointmentResponseDTO>builder().result(service.createAppointment(requestDTO)).build();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_RECEPTIONIST')")
    public ApiResponse<AppointmentResponseDTO> update(@PathVariable Long id, @Valid @RequestBody AppointmentRequestDTO requestDTO) {
        return ApiResponse.<AppointmentResponseDTO>builder().result(service.updateAppointment(id, requestDTO)).build();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_DOCTOR', 'ROLE_RECEPTIONIST')")
    public ApiResponse<PageResponse<AppointmentResponseDTO>> getAppointmentsPaging(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ApiResponse.<PageResponse<AppointmentResponseDTO>>builder()
                .result(service.getAppointmentsPaging(page, size))
                .build();
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_DOCTOR', 'ROLE_RECEPTIONIST')")
    public ApiResponse<List<AppointmentResponseDTO>> searchAppointments(@RequestParam String keyword) {
        return ApiResponse.<List<AppointmentResponseDTO>>builder()
                .result(service.searchAppointments(keyword))
                .build();
    }

    @GetMapping("/booked-slots")
    @PreAuthorize("hasAnyAuthority('ROLE_PATIENT', 'ROLE_ADMIN', 'ROLE_RECEPTIONIST')")
    public ApiResponse<List<String>> getBookedSlots(
            @RequestParam Long doctorId,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate date) {
        return ApiResponse.<List<String>>builder()
                .result(service.getBookedSlots(doctorId, date))
                .build();
    }

    @PostMapping("/book")
    @PreAuthorize("hasAuthority('ROLE_PATIENT')")
    public ApiResponse<PatientAppointmentResponseDTO> bookAppointment(
            Authentication authentication,
            @Valid @RequestBody PatientBookAppointmentRequestDTO request) {
        return ApiResponse.<PatientAppointmentResponseDTO>builder()
                .result(service.bookByPatient(authentication.getName(), request))
                .build();
    }
    @GetMapping("/my")
    @PreAuthorize("hasAuthority('ROLE_PATIENT')")
    public ApiResponse<List<PatientAppointmentResponseDTO>> getMyAppointments(Authentication authentication) {
        return ApiResponse.<List<PatientAppointmentResponseDTO>>builder()
                .result(service.getMyAppointments(authentication.getName()))
                .build();
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('ROLE_PATIENT')")
    public ApiResponse<String> cancelMyAppointment(
            Authentication authentication,
            @PathVariable Long id) {
        service.cancelByPatient(authentication.getName(), id);
        return ApiResponse.<String>builder()
                .result("Đã hủy lịch hẹn thành công!")
                .build();
    }

}