package com.example.projectIntern.appointment.service;

import com.example.projectIntern.appointment.dto.*;
import com.example.projectIntern.appointment.entity.Appointment;
import com.example.projectIntern.appointment.mapper.AppointmentMapper;
import com.example.projectIntern.appointment.repository.AppointmentRepository;
import com.example.projectIntern.common.enums.AppointmentStatus;
import com.example.projectIntern.common.exception.AppException;
import com.example.projectIntern.common.exception.ErrorCode;
import com.example.projectIntern.common.response.PageResponse;
import com.example.projectIntern.doctor.entity.Doctor;
import com.example.projectIntern.doctor.repository.DoctorRepository;
import com.example.projectIntern.patient.entity.Patient;
import com.example.projectIntern.patient.repository.PatientRepository;
import com.example.projectIntern.user.entity.User;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentMapper appointmentMapper;

    @Override
    public List<AppointmentResponseDTO> getAllAppointments() {
        return appointmentRepository.findAll().stream().map(appointmentMapper::toResponseDTO).collect(Collectors.toList());
    }

    @Override
    public AppointmentResponseDTO getAppointmentById(Long id) {
        Appointment app = appointmentRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));
        return appointmentMapper.toResponseDTO(app);
    }

    @Override
    @Transactional
    public AppointmentResponseDTO createAppointment(AppointmentRequestDTO requestDTO) {
        Patient patient = patientRepository.findById(requestDTO.getPatientId())
                .orElseThrow(() -> new AppException(ErrorCode.PATIENT_NOT_FOUND));
        Doctor doctor = doctorRepository.findById(requestDTO.getDoctorId())
                .orElseThrow(() -> new AppException(ErrorCode.DOCTOR_NOT_FOUND));

        if (Boolean.FALSE.equals(doctor.getIsActive())) {
            throw new RuntimeException("Bác sĩ hiện tạm ngưng nhận lịch khám!");
        }

        // Chặn trùng giờ của Bác sĩ
        if (appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                doctor.getId(), requestDTO.getAppointmentDate(), requestDTO.getAppointmentTime(), AppointmentStatus.CANCELLED)) {
            throw new RuntimeException("Bác sĩ này đã có lịch hẹn khác vào cùng ngày và khung giờ!");
        }

        // Chặn trùng giờ của Bệnh nhân
        if (appointmentRepository.existsByPatientIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                patient.getId(), requestDTO.getAppointmentDate(), requestDTO.getAppointmentTime(), AppointmentStatus.CANCELLED)) {
            throw new RuntimeException("Bệnh nhân này đã có lịch hẹn khác vào cùng ngày và khung giờ!");
        }

        Appointment appointment = appointmentMapper.toEntity(requestDTO);
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        if (requestDTO.getStatus() == null) appointment.setStatus(AppointmentStatus.PENDING);

        return appointmentMapper.toResponseDTO(appointmentRepository.save(appointment));
    }

    private User getCurrentUser() {
        return (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @Override
    @Transactional
    public AppointmentResponseDTO updateAppointment(Long id, AppointmentRequestDTO request) {
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));

        Doctor newDoctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new AppException(ErrorCode.DOCTOR_NOT_FOUND));

        if (!Boolean.TRUE.equals(newDoctor.getIsActive())) {
            throw new AppException(ErrorCode.DOCTOR_NOT_FOUND);
        }

        // Nếu không phải đang chuyển sang CANCELLED thì phải kiểm tra trùng 2 chiều
        if (request.getStatus() != AppointmentStatus.CANCELLED) {
            boolean isDoctorConflict = appointmentRepository
                    .existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
                            newDoctor.getId(),
                            request.getAppointmentDate(),
                            request.getAppointmentTime(),
                            AppointmentStatus.CANCELLED,
                            id
                    );
            if (isDoctorConflict) {
                throw new RuntimeException("Bác sĩ được chọn đã có lịch hẹn khác vào khung giờ này!");
            }

            boolean isPatientConflict = appointmentRepository
                    .existsByPatientIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
                            appointment.getPatient().getId(),
                            request.getAppointmentDate(),
                            request.getAppointmentTime(),
                            AppointmentStatus.CANCELLED,
                            id
                    );
            if (isPatientConflict) {
                throw new RuntimeException("Bệnh nhân đã có một lịch hẹn khác trùng khung giờ này!");
            }
        }

        appointment.setDoctor(newDoctor);
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        if (request.getStatus() != null) {
            appointment.setStatus(request.getStatus());
        }
        appointment.setReason(request.getReason());

        return appointmentMapper.toResponseDTO(appointmentRepository.save(appointment));
    }

    @Override
    public PageResponse<AppointmentResponseDTO> getAppointmentsPaging(int page, int size) {
        int pageNo = Math.max(page - 1, 0);
        Pageable pageable = PageRequest.of(pageNo, size, Sort.by("createdAt").descending());

        User currentUser = getCurrentUser();
        Page<Appointment> appointmentPage;

        if (currentUser.getRole().getName().equals("ROLE_DOCTOR")) {
            appointmentPage = appointmentRepository.findByDoctorUserId(currentUser.getId(), pageable);
        } else {
            appointmentPage = appointmentRepository.findAll(pageable);
        }

        List<AppointmentResponseDTO> dtoList = appointmentPage.getContent().stream()
                .map(appointmentMapper::toResponseDTO).collect(Collectors.toList());

        return PageResponse.<AppointmentResponseDTO>builder()
                .currentPage(page).pageSize(size)
                .totalPages(appointmentPage.getTotalPages())
                .totalElements(appointmentPage.getTotalElements())
                .data(dtoList).build();
    }

    @Override
    public List<AppointmentResponseDTO> searchAppointments(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return List.of();
        }

        List<Appointment> appointments = appointmentRepository.searchAppointments(keyword.trim());

        User currentUser = getCurrentUser();
        if (currentUser.getRole().getName().equals("ROLE_DOCTOR")) {
            appointments = appointments.stream()
                    .filter(a -> a.getDoctor().getUser().getId().equals(currentUser.getId()))
                    .collect(Collectors.toList());
        }

        return appointments.stream()
                .map(appointmentMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<String> getBookedSlots(Long doctorId, LocalDate date) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm");
        return appointmentRepository
                .findBookedTimesByDoctorAndDate(doctorId, date, AppointmentStatus.CANCELLED)
                .stream()
                .map(time -> time.format(formatter))
                .distinct()
                .toList();
    }

    @Override
    @Transactional
    public PatientAppointmentResponseDTO bookByPatient(String username, PatientBookAppointmentRequestDTO request) {
        if (request.getAppointmentDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Không thể đặt lịch khám cho ngày trong quá khứ!");
        }

        Patient patient = patientRepository.findByUserUsername(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hồ sơ bệnh nhân"));

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bác sĩ"));

        if (Boolean.FALSE.equals(doctor.getIsActive())) {
            throw new RuntimeException("Bác sĩ hiện tạm ngưng nhận lịch khám!");
        }

        // 1. Chặn nhiều bệnh nhân đặt trùng 1 bác sĩ tại cùng ngày & giờ
        boolean doctorBusy = appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                doctor.getId(),
                request.getAppointmentDate(),
                request.getAppointmentTime(),
                AppointmentStatus.CANCELLED
        );
        if (doctorBusy) {
            throw new RuntimeException("Khung giờ này của bác sĩ đã có người đặt. Vui lòng chọn giờ hoặc bác sĩ khác!");
        }

        // 2. Chặn chính bệnh nhân này đặt 2 lịch trùng ngày & giờ
        boolean patientBusy = appointmentRepository.existsByPatientIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
                patient.getId(),
                request.getAppointmentDate(),
                request.getAppointmentTime(),
                AppointmentStatus.CANCELLED
        );
        if (patientBusy) {
            throw new RuntimeException("Bạn đã có một lịch hẹn khác vào cùng ngày và khung giờ này!");
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setReason(request.getReason());
        appointment.setStatus(AppointmentStatus.PENDING);

        Appointment saved = appointmentRepository.save(appointment);
        return toPatientAppointmentDTO(saved);
    }

    @Override
    public List<PatientAppointmentResponseDTO> getMyAppointments(String username) {
        Patient patient = patientRepository.findByUserUsername(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hồ sơ bệnh nhân"));

        return appointmentRepository
                .findByPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(patient.getId())
                .stream()
                .map(this::toPatientAppointmentDTO)
                .toList();
    }

    @Override
    @Transactional
    public void cancelByPatient(String username, Long appointmentId) {
        Patient patient = patientRepository.findByUserUsername(username)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hồ sơ bệnh nhân"));

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy lịch hẹn"));

        if (!appointment.getPatient().getId().equals(patient.getId())) {
            throw new RuntimeException("Bạn không có quyền hủy lịch hẹn này!");
        }

        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new RuntimeException("Chỉ có thể hủy lịch hẹn đang ở trạng thái Chờ xác nhận (PENDING)!");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.save(appointment);
    }

    private PatientAppointmentResponseDTO toPatientAppointmentDTO(Appointment app) {
        return PatientAppointmentResponseDTO.builder()
                .id(app.getId())
                .doctorId(app.getDoctor().getId())
                .doctorName(app.getDoctor().getUser().getFullName())
                .specialty(app.getDoctor().getSpecialty())
                .consultationFee(app.getDoctor().getConsultationFee())
                .appointmentDate(app.getAppointmentDate())
                .appointmentTime(app.getAppointmentTime())
                .status(app.getStatus().name())
                .reason(app.getReason())
                .build();
    }
}