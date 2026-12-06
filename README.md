# SmartClinic Backend — Hệ thống Quản lý Phòng khám (`clinic-management`)

Hệ thống Backend RESTful API phục vụ quản lý vận hành phòng khám đa khoa **SmartClinic**, được phát triển bằng **Java 21** và **Spring Boot 4.0**. Dự án hiện thực hóa quy trình nghiệp vụ khép kín từ tiếp đón bệnh nhân, điều phối lịch hẹn, khám lâm sàng, kê đơn thuốc trừ kho giao dịch cho đến tự động tổng hợp viện phí và thống kê báo cáo thời gian thực.

- **Sinh viên thực hiện:** Ngô Quyết Thắng (MSV: A47084)
- **Đơn vị:** Khoa Công nghệ Thông tin — Trường Đại học Thăng Long
- **Giảng viên hướng dẫn:** TS. Nguyễn Trung Thực

---

## Mục lục

- [Tính năng nổi bật](#tính-năng-nổi-bật)
- [Công nghệ sử dụng](#công-nghệ-sử-dụng)
- [Kiến trúc và cấu trúc thư mục](#kiến-trúc-và-cấu-trúc-thư-mục)
- [Thiết kế cơ sở dữ liệu](#thiết-kế-cơ-sở-dữ-liệu)
- [Hướng dẫn cài đặt và khởi chạy](#hướng-dẫn-cài-đặt-và-khởi-chạy)
- [Ma trận phân quyền và danh sách API chính](#ma-trận-phân-quyền-và-danh-sách-api-chính)
- [Chuẩn hóa phản hồi và xử lý ngoại lệ](#chuẩn-hóa-phản-hồi-và-xử-lý-ngoại-lệ)
- [Kiểm thử hệ thống với Postman](#kiểm-thử-hệ-thống-với-postman)

---

## Tính năng nổi bật

- **Bảo mật đa lớp (Defense-in-Depth):**
    - Xác thực phi trạng thái (**Stateless Authentication**) bằng **JWT** (`JwtAuthenticationFilter` + `JwtService`), kiểm tra đồng thời chữ ký số, thời hạn token và trạng thái hoạt động tài khoản (`is_active = 1`).
    - Phân quyền chức năng theo vai trò (**RBAC**) với `@PreAuthorize` cho 4 nhóm người dùng: `ROLE_ADMIN`, `ROLE_RECEPTIONIST`, `ROLE_DOCTOR`, `ROLE_PATIENT`.
    - Kiểm soát quyền sở hữu dữ liệu mức bản ghi (**Data-Level Ownership**): chặn bác sĩ thao tác chéo bệnh án/đơn thuốc của đồng nghiệp và chống lỗ hổng **IDOR** bằng cơ chế định danh chủ thể `/api/v1/patients/me`.
    - Bảo vệ tài khoản quản trị tối cao (`admin_tong`) khỏi thao tác khóa/xóa nhầm (`CANNOT_DELETE_DEFAULT_ADMIN`).
- **Quy trình nghiệp vụ y tế khép kín:**
    - **Điều phối lịch hẹn:** Ràng buộc ngày đặt từ hiện tại trở đi (`@FutureOrPresent`), phát hiện xung đột khung giờ của bác sĩ và quản lý vòng đời trạng thái (`PENDING` → `CONFIRMED` → `COMPLETED` / `CANCELLED`).
    - **Bệnh án điện tử:** Chỉ cho phép lập bệnh án khi lịch hẹn đã ở trạng thái `CONFIRMED`, tự động chuyển lịch hẹn sang `COMPLETED` sau khi lưu.
    - **Kê đơn thuốc giao dịch nguyên tử (`@Transactional`):** Tự động kiểm tra tồn kho khả dụng, trừ kho `medicines.stock_quantity`, chốt đơn giá lịch sử (`unit_price`) tại thời điểm kê đơn và hoàn tác toàn bộ (**Rollback**) nếu bất kỳ thuốc nào vượt tồn kho.
    - **Tự động hóa viện phí:** Tự động tổng hợp công khám (`consultation_fee`) và tổng tiền thuốc (`SUM(quantity * unit_price)`) từ lịch hẹn để xuất hóa đơn và ghi nhận thanh toán (`CASH` / `BANK_TRANSFER`).
    - **Dashboard phân tích thời gian thực:** Tổng hợp 4 chỉ số KPI vận hành, cơ cấu trạng thái lịch hẹn, chuỗi xu hướng 7 ngày gần nhất và tỷ trọng nhân sự theo chuyên khoa.

---

## Công nghệ sử dụng

| Thành phần | Công nghệ / Phiên bản | Vai trò |
| :--- | :--- | :--- |
| **Ngôn ngữ & Framework** | Java 21 (JDK 21), Spring Boot 4.0 | Xây dựng lõi RESTful Web Services |
| **Truy cập dữ liệu** | Spring Data JPA, Hibernate ORM | Ánh xạ đối tượng – quan hệ và truy vấn JPQL |
| **Cơ sở dữ liệu** | MySQL 8.0 (`clinic_management`) | Lưu trữ 10 bảng dữ liệu quan hệ |
| **Bảo mật** | Spring Security 6, JJWT (`jjwt-api`), BCrypt | Xác thực JWT, mã hóa mật khẩu và phân quyền RBAC |
| **Tiện ích phát triển** | MapStruct, Lombok, Jakarta Validation | Tự động ánh xạ Entity ↔ DTO, giảm boilerplate code và validation |
| **Build & Kiểm thử** | Maven, Postman | Quản lý thư viện phụ thuộc, đóng gói và kiểm thử API |

---

## Kiến trúc và cấu trúc thư mục

Dự án kết hợp giữa **Tổ chức theo miền nghiệp vụ (Package-by-Feature)** và **Kiến trúc phân lớp 6 tầng** (`controller`, `dto`, `entity`, `mapper`, `repository`, `service`) dưới package gốc `com.example.projectIntern`:

```text
src/main/java/com/example/projectIntern/
├── ProjectInternApplication.java          # Lớp khởi chạy ứng dụng Spring Boot
├── configuration/                         # Cấu hình hạt nhân ứng dụng & bảo mật
│   ├── ApplicationConfig.java             # UserDetailsService, BCryptPasswordEncoder, AuthenticationManager
│   └── SecurityConfig.java                # SecurityFilterChain, CORS, CSRF disable, Stateless Session
├── security/                              # Hạ tầng xử lý mã thông báo JWT
│   ├── JwtService.java                    # Sinh token, ký HMAC-SHA256, giải mã & kiểm tra hợp lệ
│   ├── JwtAuthenticationFilter.java       # Chốt chặn tiền xử lý mọi HTTP Request
│   ├── JwtAuthenticationEntryPoint.java   # Chuẩn hóa phản hồi lỗi xác thực HTTP 401
│   └── JwtAccessDeniedHandler.java        # Chuẩn hóa phản hồi từ chối truy cập HTTP 403
├── common/                                # Thành phần dùng chung toàn hệ thống
│   ├── entity/BaseEntity.java             # @MappedSuperclass quản lý created_at, updated_at
│   ├── enums/                             # AppointmentStatus, Gender, InvoiceStatus, PaymentMethod
│   ├── exception/                         # AppException, ErrorCode (25 mã lỗi), GlobalExceptionHandler
│   └── response/                          # ApiResponse<T>, PageResponse<T>
├── auth/                                  # Đăng nhập và cấp phát JWT Token
├── user/                                  # Quản lý tài khoản nhân sự và phân vai trò
├── doctor/                                # Quản lý hồ sơ chuyên môn bác sĩ & phí khám
├── patient/                               # Quản lý hồ sơ bệnh nhân & cổng tự phục vụ (/me)
├── appointment/                           # Điều phối lịch hẹn khám & kiểm tra trùng lịch
├── medicalrecord/                         # Quản lý hồ sơ bệnh án điện tử
├── medicine/                              # Quản lý danh mục dược phẩm & tồn kho
├── prescription/                          # Kê đơn thuốc điện tử & trừ kho giao dịch
├── invoice/                               # Tự động tính viện phí & xác nhận thanh toán
└── dashboard/                             # Thống kê KPI và dữ liệu biểu đồ thời gian thực
```

---

## Thiết kế cơ sở dữ liệu

Cơ sở dữ liệu `clinic_management` trên MySQL gồm **10 bảng quan hệ**:

1. `roles`: Danh mục vai trò (`ROLE_ADMIN`, `ROLE_RECEPTIONIST`, `ROLE_DOCTOR`, `ROLE_PATIENT`).
2. `users`: Tài khoản đăng nhập, mật khẩu mã hóa BCrypt, trạng thái `is_active` và khóa ngoại `role_id`.
3. `doctors`: Thông tin chuyên khoa, số năm kinh nghiệm, phí khám (`consultation_fee`), liên kết 1–1 với `users`.
4. `patients`: Thông tin hành chính bệnh nhân, liên hệ khẩn cấp, liên kết tùy chọn (`0..1`) với `users` (hỗ trợ cả bệnh nhân vãng lai và bệnh nhân có tài khoản).
5. `appointments`: Lịch hẹn khám kết nối `patients` và `doctors` theo ngày/giờ và trạng thái.
6. `medical_records`: Kết quả chẩn đoán lâm sàng gắn 1–1 với `appointments`.
7. `medicines`: Danh mục thuốc, hoạt chất, đơn vị tính, đơn giá và số lượng tồn kho (`stock_quantity`).
8. `prescriptions`: Đơn thuốc tổng quát gắn 1–1 với `medical_records`.
9. `prescription_details`: Chi tiết từng thuốc kê đơn, liều dùng, số ngày và đơn giá chốt (`unit_price`).
10. `invoices`: Hóa đơn viện phí gắn 1–1 với `appointments`, lưu tách bạch `consultation_fee`, `medicine_fee`, `total_amount`, phương thức và thời điểm thanh toán (`paid_at`).

---

## Hướng dẫn cài đặt và khởi chạy

### 1. Yêu cầu môi trường
- **JDK 21** trở lên
- **MySQL Server 8.0** trở lên
- **Maven 3.9+** (hoặc sử dụng Maven Wrapper `./mvnw` đi kèm dự án)

### 2. Khởi tạo cơ sở dữ liệu
Tạo database trên MySQL và khởi tạo sẵn 4 vai trò mặc định:

```sql
CREATE DATABASE IF NOT EXISTS clinic_management
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE clinic_management;

-- Sau khi ứng dụng khởi chạy lần đầu và Hibernate tạo bảng, đảm bảo bảng roles có đủ 4 vai trò:
INSERT INTO roles (id, name) VALUES
  (1, 'ROLE_ADMIN'),
  (2, 'ROLE_RECEPTIONIST'),
  (3, 'ROLE_DOCTOR'),
  (4, 'ROLE_PATIENT');
```

### 3. Cấu hình biến môi trường
Tệp cấu hình `src/main/resources/application.yml` sử dụng các biến môi trường sau:

```yaml
spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    driver-class-name: com.mysql.cj.jdbc.Driver
  jackson:
    date-format: "yyyy-MM-dd HH:mm:ss"
    time-zone: Asia/Ho_Chi_Minh
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true

jwt:
  secret: ${JWT_SECRET_KEY}
  expiration: ${JWT_EXPIRATION:86400000}

server:
  port: ${PORT:8080}
```

Thiết lập biến môi trường trước khi chạy (ví dụ trên Linux/macOS hoặc trong Run Configuration của IntelliJ IDEA):

```bash
export DB_URL="jdbc:mysql://localhost:3306/clinic_management?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
export JWT_SECRET_KEY="YourSuperSecretKeyForJwtSigningWithAtLeast256BitsLength"
export JWT_EXPIRATION=86400000
export PORT=8080
```

### 4. Biên dịch và chạy ứng dụng

```bash
# Biên dịch kiểm tra mã nguồn (bao gồm sinh mã MapStruct)
./mvnw clean compile

# Khởi chạy server Backend
./mvnw spring-boot:run
```

Máy chủ sẽ khởi chạy tại địa chỉ: `http://localhost:8080`.

---

## Ma trận phân quyền và danh sách API chính

Mọi API (ngoại trừ `/api/v1/auth/**`) đều yêu cầu gửi kèm Header:
`Authorization: Bearer <JWT_TOKEN>`

| Module | Method | Endpoint | Vai trò được phép | Mô tả chức năng |
| :--- | :--- | :--- | :--- | :--- |
| **Auth** | `POST` | `/api/v1/auth/login` | Công khai | Đăng nhập và nhận JWT Token |
| **User** | `GET` | `/api/v1/users/page` | `ADMIN` | Lấy danh sách tài khoản phân trang |
| **User** | `POST` | `/api/v1/users` | `ADMIN` | Tạo tài khoản mới (tự đồng bộ hồ sơ Bác sĩ nếu `roleId = 3`) |
| **User** | `PUT` / `DELETE` | `/api/v1/users/{id}` | `ADMIN` | Cập nhật hoặc khóa mềm tài khoản (bảo vệ `admin_tong`) |
| **Doctor** | `GET` | `/api/v1/doctors/page` | `ADMIN`, `RECEPTIONIST`, `PATIENT` | Xem danh sách bác sĩ, chuyên khoa và phí khám |
| **Doctor** | `POST` / `PUT` | `/api/v1/doctors` | `ADMIN` | Tạo hoặc cập nhật hồ sơ chuyên môn bác sĩ |
| **Patient** | `GET` / `POST` / `PUT` | `/api/v1/patients` | `ADMIN`, `RECEPTIONIST` | Tiếp nhận, tra cứu và cập nhật hồ sơ bệnh nhân |
| **Patient** | `GET` / `PUT` | `/api/v1/patients/me` | `PATIENT` | Bệnh nhân tự xem và cập nhật thông tin cá nhân |
| **Appointment** | `GET` | `/api/v1/appointments/page` | Tất cả vai trò | Xem danh sách lịch hẹn (tự lọc theo bác sĩ/bệnh nhân) |
| **Appointment** | `POST` | `/api/v1/appointments` | `ADMIN`, `RECEPTIONIST`, `PATIENT` | Đặt lịch hẹn mới (kiểm tra trùng lịch bác sĩ) |
| **Appointment** | `PUT` | `/api/v1/appointments/{id}` | `ADMIN`, `RECEPTIONIST`, `DOCTOR` | Cập nhật thông tin hoặc xác nhận trạng thái (`CONFIRMED`) |
| **Medical Record** | `POST` / `PUT` | `/api/v1/medical-records` | `ADMIN`, `DOCTOR` | Lập bệnh án (yêu cầu `CONFIRMED`) & tự chuyển lịch sang `COMPLETED` |
| **Medicine** | `GET` | `/api/v1/medicines/page` | `ADMIN`, `DOCTOR`, `RECEPTIONIST` | Tra cứu danh mục thuốc và số lượng tồn kho |
| **Medicine** | `POST` / `PUT` | `/api/v1/medicines` | `ADMIN` | Thêm thuốc mới, nhập kho hoặc điều chỉnh giá |
| **Prescription** | `POST` | `/api/v1/prescriptions` | `ADMIN`, `DOCTOR` | Kê đơn thuốc điện tử, tự động trừ tồn kho `@Transactional` |
| **Invoice** | `POST` | `/api/v1/invoices/generate/{appointmentId}` | `ADMIN`, `RECEPTIONIST` | Tự động tính công khám + tiền thuốc và xuất hóa đơn |
| **Invoice** | `PUT` | `/api/v1/invoices/{id}/pay` | `ADMIN`, `RECEPTIONIST` | Xác nhận thanh toán (`?method=CASH` hoặc `BANK_TRANSFER`) |
| **Dashboard** | `GET` | `/api/v1/dashboard/overview` | `ADMIN`, `RECEPTIONIST` | Lấy chỉ số KPI và dữ liệu biểu đồ thống kê |

---

## Chuẩn hóa phản hồi và xử lý ngoại lệ

### Cấu trúc phản hồi thành công (`ApiResponse<T>`)

```json
{
  "code": 1000,
  "message": "Thành công",
  "result": {
    "id": 12,
    "patientName": "Nguyễn Văn An",
    "status": "CONFIRMED"
  }
}
```

### Cấu trúc phản hồi lỗi chuẩn hóa (`GlobalExceptionHandler`)

```json
{
  "code": 1023,
  "message": "Lịch hẹn phải được Xác Nhận (CONFIRMED) mới có thể lập bệnh án"
}
```

Một số mã lỗi nghiệp vụ tiêu biểu trong `ErrorCode`:
- `1015` (`OUT_OF_STOCK`): Thuốc trong kho không đủ số lượng (tự động Rollback giao dịch).
- `1020` (`INVOICE_ALREADY_PAID`): Hóa đơn này đã được thanh toán.
- `1021` (`UNAUTHENTICATED` — HTTP 401): Chưa đăng nhập hoặc Token không hợp lệ/hết hạn.
- `1022` (`FORBIDDEN` — HTTP 403): Không có quyền truy cập chức năng hoặc thao tác chéo dữ liệu.
- `1023` (`APPOINTMENT_NOT_CONFIRMED` — HTTP 400): Lịch hẹn chưa được xác nhận tại quầy lễ tân.
- `1024` (`CANNOT_DELETE_DEFAULT_ADMIN` — HTTP 403): Không thể khóa/xóa tài khoản quản trị viên mặc định.

---

## Kiểm thử hệ thống với Postman

Bộ kịch bản kiểm thử tích hợp gồm **17 Test Cases (`TC01` – `TC17`)** bao phủ toàn bộ luồng xác thực, phân quyền và nghiệp vụ:
1. Gọi `POST /api/v1/auth/login` để lấy `result.token`.
2. Cấu hình `Authorization -> Bearer Token` trong Postman cho các request tiếp theo.
3. Kiểm chứng luồng khép kín: Tạo lịch hẹn (`PENDING`) → Xác nhận đến khám (`CONFIRMED`) → Lập bệnh án (`COMPLETED`) → Kê đơn trừ kho (`@Transactional`) → Xuất hóa đơn (`UNPAID`) → Xác nhận thu ngân (`PAID`).