package com.example.projectIntern.user.service;

import com.example.projectIntern.appointment.repository.AppointmentRepository;
import com.example.projectIntern.common.enums.AppointmentStatus;
import com.example.projectIntern.common.exception.AppException;
import com.example.projectIntern.common.exception.ErrorCode;
import com.example.projectIntern.doctor.entity.Doctor;
import com.example.projectIntern.doctor.repository.DoctorRepository;
import com.example.projectIntern.user.dto.*;
import com.example.projectIntern.user.entity.Role;
import com.example.projectIntern.user.entity.User;
import com.example.projectIntern.user.mapper.UserMapper;
import com.example.projectIntern.user.repository.RoleRepository;
import com.example.projectIntern.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder; // Thư viện mã hóa
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponseDTO createUser(UserRequestDTO request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new AppException(ErrorCode.USER_EXISTED);
        }
        if (request.getEmail() != null && userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        Role role = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

        User user = userMapper.toEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setIsActive(true);
        User savedUser = userRepository.save(user);

        // Nếu tạo tài khoản với quyền Bác sĩ -> Tự động khởi tạo hồ sơ bên bảng doctors
        if ("ROLE_DOCTOR".equals(role.getName())) {
            syncCreateDoctorProfile(savedUser);
        }

        return userMapper.toResponseDTO(savedUser);
    }

    @Override
    @Transactional
    public UserResponseDTO updateUser(Long id, UserRequestDTO request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        Role newRole = roleRepository.findById(request.getRoleId())
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

        boolean wasDoctor = "ROLE_DOCTOR".equals(user.getRole().getName());
        boolean isNowDoctor = "ROLE_DOCTOR".equals(newRole.getName());

        // 1. Nếu đang là Bác sĩ mà bị khóa tài khoản (isActive = false) HOẶC bị đổi sang role khác
        if (wasDoctor && (Boolean.FALSE.equals(request.getIsActive()) || !isNowDoctor)) {
            validateAndDeactivateDoctor(user.getId());
        }

        // 2. Cập nhật thông tin từ DTO (giữ nguyên hàm updateEntityFromDTO của bạn)
        userMapper.updateEntityFromDTO(request, user);
        user.setRole(newRole);

        if (request.getIsActive() != null) {
            user.setIsActive(request.getIsActive());
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        User updatedUser = userRepository.save(user);

        // 3. Nếu tài khoản mang quyền Bác sĩ và đang hoạt động -> Đồng bộ tạo/kích hoạt hồ sơ bác sĩ
        if (isNowDoctor && !Boolean.FALSE.equals(updatedUser.getIsActive())) {
            syncCreateDoctorProfile(updatedUser);
        }

        return userMapper.toResponseDTO(updatedUser);
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if ("admin_tong".equalsIgnoreCase(user.getUsername())) {
            throw new AppException(ErrorCode.CANNOT_DELETE_DEFAULT_ADMIN);
        }

        // Nếu tài khoản là Bác sĩ -> Kiểm tra lịch hẹn chưa khám & khóa đồng thời bảng doctors
        if ("ROLE_DOCTOR".equals(user.getRole().getName())) {
            validateAndDeactivateDoctor(user.getId());
        }

        user.setIsActive(false);
        userRepository.save(user);
    }

    // Hàm hỗ trợ: Tự động tạo hoặc kích hoạt lại hồ sơ bác sĩ
    private void syncCreateDoctorProfile(User user) {
        Doctor doctor = doctorRepository.findByUserId(user.getId()).orElse(null);
        if (doctor == null) {
            Doctor newDoctor = new Doctor();
            newDoctor.setUser(user);
            newDoctor.setSpecialty("Đa khoa"); // Giá trị mặc định, Admin có thể sửa sau ở trang Bác sĩ
            newDoctor.setExperienceYears(0);
            newDoctor.setConsultationFee(BigDecimal.ZERO);
            newDoctor.setIsActive(true);
            doctorRepository.save(newDoctor);
        } else if (!Boolean.TRUE.equals(doctor.getIsActive())) {
            doctor.setIsActive(true);
            doctorRepository.save(doctor);
        }
    }

    // Hàm hỗ trợ: Chặn xóa nếu còn lịch hẹn PENDING/CONFIRMED, ngược lại thì khóa hồ sơ bác sĩ
    private void validateAndDeactivateDoctor(Long userId) {
        doctorRepository.findByUserId(userId).ifPresent(doctor -> {
            boolean hasActiveAppointments = appointmentRepository.existsByDoctorIdAndStatusIn(
                    doctor.getId(),
                    List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED)
            );
            if (hasActiveAppointments) {
                throw new AppException(ErrorCode.DOCTOR_HAS_ACTIVE_APPOINTMENTS);
            }
            doctor.setIsActive(false);
            doctorRepository.save(doctor);
        });
    }
    @Override
    public List<UserResponseDTO> getAllActiveUsers() {
        List<User> users = userRepository.findByIsActiveTrue();

        return users.stream()
                .map(userMapper::toResponseDTO)
                .toList();
    }
    @Override
    public UserResponseDTO getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        return userMapper.toResponseDTO(user);
    }
    @Override
    public MyProfileResponseDTO getMyProfile(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        MyProfileResponseDTO.MyProfileResponseDTOBuilder builder = MyProfileResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .roleName(user.getRole().getName());

        if ("ROLE_DOCTOR".equals(user.getRole().getName())) {
            doctorRepository.findByUserId(user.getId()).ifPresent(doc -> builder
                    .doctorId(doc.getId())
                    .specialty(doc.getSpecialty())
                    .experienceYears(doc.getExperienceYears())
                    .consultationFee(doc.getConsultationFee()));
        }

        return builder.build();
    }

    @Override
    @Transactional
    public MyProfileResponseDTO updateMyProfile(String username, UpdateMyProfileRequestDTO request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().trim();
            if (!newEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(newEmail)) {
                throw new AppException(ErrorCode.EMAIL_EXISTED);
            }
            user.setEmail(newEmail);
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone().trim());
        }
        userRepository.save(user);

        if ("ROLE_DOCTOR".equals(user.getRole().getName())) {
            doctorRepository.findByUserId(user.getId()).ifPresent(doc -> {
                if (request.getSpecialty() != null && !request.getSpecialty().isBlank()) {
                    doc.setSpecialty(request.getSpecialty().trim());
                }
                if (request.getExperienceYears() != null) {
                    doc.setExperienceYears(request.getExperienceYears());
                }
                if (request.getConsultationFee() != null) {
                    doc.setConsultationFee(request.getConsultationFee());
                }
                doctorRepository.save(doc);
            });
        }

        return getMyProfile(username);
    }

    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordRequestDTO request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new RuntimeException("Mật khẩu hiện tại không chính xác!");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new RuntimeException("Mật khẩu mới không được trùng với mật khẩu hiện tại!");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }
}