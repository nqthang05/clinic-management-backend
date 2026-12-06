package com.example.projectIntern.appointment.repository;

import com.example.projectIntern.appointment.entity.Appointment;
import com.example.projectIntern.common.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    long countByAppointmentDate(LocalDate date);

    Page<Appointment> findByDoctorUserId(Long userId, Pageable pageable);

    @Query("SELECT a FROM Appointment a WHERE LOWER(a.patient.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR a.patient.phone LIKE CONCAT('%', :keyword, '%')")
    List<Appointment> searchAppointments(@Param("keyword") String keyword);

    @Query("SELECT a.status, COUNT(a) FROM Appointment a GROUP BY a.status")
    List<Object[]> countAppointmentsByStatus();

    @Query("SELECT a.appointmentDate, COUNT(a) FROM Appointment a WHERE a.appointmentDate >= :startDate GROUP BY a.appointmentDate ORDER BY a.appointmentDate ASC")
    List<Object[]> countAppointmentsByDateFrom(@Param("startDate") LocalDate startDate);

    boolean existsByDoctorIdAndStatusIn(Long doctorId, List<AppointmentStatus> statuses);

    // 1. Kiểm tra bác sĩ đã có lịch hẹn (chưa bị hủy) vào cùng ngày & giờ chưa (tạo mới)
    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus status
    );

    // 2. Kiểm tra bác sĩ trùng lịch khi cập nhật (loại trừ chính lịch đang sửa)
    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus status,
            Long id
    );

    // 3. Kiểm tra bệnh nhân đã có lịch hẹn (chưa bị hủy) vào cùng ngày & giờ chưa (tạo mới)
    boolean existsByPatientIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
            Long patientId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus status
    );

    // 4. Kiểm tra bệnh nhân trùng lịch khi cập nhật (loại trừ chính lịch đang sửa)
    boolean existsByPatientIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
            Long patientId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus status,
            Long id
    );

    // 5. Lấy danh sách khung giờ đã kín của một bác sĩ trong ngày
    @Query("SELECT a.appointmentTime FROM Appointment a WHERE a.doctor.id = :doctorId AND a.appointmentDate = :date AND a.status <> :cancelledStatus")
    List<LocalTime> findBookedTimesByDoctorAndDate(
            @Param("doctorId") Long doctorId,
            @Param("date") LocalDate date,
            @Param("cancelledStatus") AppointmentStatus cancelledStatus
    );

    List<Appointment> findByPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(Long patientId);
}