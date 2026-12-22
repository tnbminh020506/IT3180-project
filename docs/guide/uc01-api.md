# Hợp đồng API UC01 · Hồ sơ sinh viên và năng lực

Trạng thái: bản nháp, chờ nhóm xác nhận. Theo sơ đồ lớp và sơ đồ tuần tự UC01, dùng nguyên [schema](../schema.md), không cần migration V101.

## Nguyên tắc nghiệp vụ

- Mỗi sinh viên có **một hồ sơ dùng chung** cho mọi học phần. Mỗi học phần có một kết quả năng lực riêng cho sinh viên đó.
- Sửa hồ sơ có hiệu lực ngay, không qua bước quản lý duyệt.
- Minh chứng được xác minh tự động khi tải lên. Chỉ kỹ năng có minh chứng phù hợp mới được xác minh. Kỹ năng tự khai chưa xác minh có trọng số thấp hơn.
- Điểm lấy từ nguồn chính thức, sinh viên và quản lý không sửa được.
- Sau khi tạo hồ sơ, sửa hồ sơ, thêm minh chứng hoặc đồng bộ điểm, hệ thống tính lại năng lực cho mọi học phần sinh viên đang ghi danh.

## Quy ước

- Tiền tố `/api/v1`. JSON dùng camelCase, thời gian ISO-8601 UTC.
- ID là UUID lưu dạng `text`. `studentId` là `tm_student.id`, không phải `tm_user.id` hay `memberId` (`tm_team_member.id`, thuộc UC02).
- Người thực hiện lấy từ phiên đăng nhập, không nhận từ body hoặc query.
- **Quản lý** là `tm_course.manager_id` của đúng học phần. Giảng viên (`instructor_id`) không mặc nhiên có quyền này.
- Trường JSON lạ trả `400`, không bỏ qua. Nhờ vậy gửi kèm điểm sẽ bị từ chối.

## Danh mục API

| ID | Phương thức và đường dẫn | Quyền | Bước tuần tự | Thành công |
|---|---|---|---|---|
| P01 | `GET /student-profiles/me` | Sinh viên | 9–10 | 200 |
| P02 | `PATCH /student-profiles/me` | Sinh viên | 11–17 | 200 |
| P03 | `POST /student-profiles/me/evidences` | Sinh viên | 18–26 | 201 |
| P04 | `GET /student-profiles/me/academic-results` | Sinh viên | 9–10 | 200 |
| P05 | `GET /courses/{courseId}/student-profiles/me/competencies` | Sinh viên của học phần | 42–43 | 200 |
| M01 | `POST /courses/{courseId}/student-profiles/ensure` | Quản lý | 1–8 | 200 |
| M02 | `POST /courses/{courseId}/student-profiles/{studentId}/grade-sync` | Quản lý | 27–30 | 200 |

Các bước 31–41 (tính lại năng lực) chạy bên trong P02, P03, M01 và M02, không có API riêng.

### P01 · Xem hồ sơ

```json
{
  "studentId": "sv001",
  "fullName": "Nguyễn Văn A",
  "className": "CNTT-01",
  "skills": ["Java", "SQL"],
  "experience": "Xây REST API cho web quản lý thư viện",
  "evidences": [
    {"evidenceId": "ev001", "evidenceType": "CERTIFICATE", "description": "Chứng chỉ Java", "verificationStatus": "VERIFIED", "verifiedSkills": ["Java"], "verifiedAt": "2026-12-07T08:20:00Z"}
  ],
  "editableFields": ["skills", "experience"],
  "updatedAt": "2026-12-07T08:20:00Z"
}
```

Sinh viên chưa có hồ sơ vẫn nhận `200` với `skills: []`, `evidences: []`, `experience: null`, `updatedAt: null`. Request này không ghi dữ liệu.

### P02 · Cập nhật hồ sơ

```json
{"skills": ["Java", "SQL", "Spring Boot"], "experience": "Xây API Spring Boot"}
```

| Trường | Bắt buộc | Giới hạn đề xuất |
|---|---|---|
| `skills` | Không | Tối đa 30 mục, mỗi mục 1–100 ký tự, không trùng khi bỏ qua hoa thường |
| `experience` | Không | Tối đa 5000 ký tự |

Cần ít nhất một trường. Trường không gửi giữ nguyên, `skills` được gửi thay toàn bộ danh sách cũ. Trả về dữ liệu như P01.

Lỗi: `400 VALIDATION_ERROR`.

### P03 · Tải minh chứng

`multipart/form-data` gồm `file` (bắt buộc), `evidenceType` (`CERTIFICATE`, `PROJECT`, `OTHER`; mặc định `OTHER`) và `description` (không bắt buộc, tối đa 500 ký tự).

```json
{"evidenceId": "ev002", "evidenceType": "PROJECT", "description": "Đồ án web", "verificationStatus": "PENDING", "verifiedSkills": [], "verifiedAt": null}
```

| `verificationStatus` | Ý nghĩa |
|---|---|
| `PENDING` | Chưa xác minh được, ví dụ dịch vụ xác minh lỗi. Minh chứng vẫn được lưu |
| `VERIFIED` | Xác minh được ít nhất một kỹ năng, liệt kê trong `verifiedSkills` |
| `REJECTED` | Nội dung không chứng minh được kỹ năng nào |

- Nhận PDF, PNG, JPEG, tối đa 10 MB. Kiểm tra theo nội dung tệp, không chỉ theo tên hoặc header.
- Tệp lưu trong `data/evidence/` với tên do server sinh (`file_id`).
- Lưu tệp và gọi `IEvidenceVerifier` **trước** khi mở giao dịch, để không giữ kết nối database trong lúc chờ. Nếu ghi database lỗi thì xóa tệp vừa lưu.

Lỗi: `400 FILE_MISSING`, `413 FILE_TOO_LARGE`, `415 UNSUPPORTED_MEDIA_TYPE`.

### P04 · Kết quả học tập

```json
{"studentId": "sv001", "available": true, "courses": [{"code": "IT1110", "semester": "20251", "score": 8.5, "credits": 4}]}
```

Đọc từ `tm_grade`, thang điểm 10. Khi chưa có điểm: `available: false`, `courses: []`.

### P05 · Năng lực theo học phần

```json
{"studentId": "sv001", "courseId": "cs01", "status": "READY", "competencies": [{"code": "BACKEND", "score": 0.82}], "hasMissingGrades": false, "calculatedAt": "2026-12-07T08:20:00Z"}
```

`score` từ 0 đến 1. Chưa có kết quả: `status: "NOT_READY"`, `competencies: []`, hai trường còn lại là `null`.

Lỗi: `403 STUDENT_NOT_ENROLLED`.

### M01 · Tạo hồ sơ cho học phần

Không có body. Với mỗi sinh viên đã ghi danh: lấy hồ sơ, hoặc tạo mới kèm điểm từ nguồn nếu chưa có, rồi tính năng lực. Gọi lại nhiều lần không tạo hồ sơ trùng.

```json
{"courseId": "cs01", "totalStudents": 45, "createdProfiles": 12}
```

### M02 · Đồng bộ điểm

Không có body. Đọc điểm mới từ nguồn, cập nhật `tm_grade` rồi tính lại năng lực. Sinh viên phải thuộc học phần của quản lý.

```json
{"studentId": "sv001", "gradeCount": 8, "syncedAt": "2026-12-07T09:00:00Z"}
```

Lỗi của M01 và M02: `403 MANAGER_NOT_ASSIGNED`, `404 RESOURCE_NOT_FOUND`.

## Xử lý bên trong

- P02, P03 và M02 tạo hồ sơ nếu chưa có. Hai yêu cầu cùng lúc vẫn chỉ tạo một hồ sơ, nhờ `unique (student_id)` và thao tác `insertIfAbsent`.
- Mỗi lần ghi phải khóa dòng `tm_student_profile`, để hai thay đổi đồng thời không tính năng lực từ dữ liệu cũ.
- Ghi dữ liệu và tính lại năng lực nằm trong cùng giao dịch. Một bước lỗi thì hủy toàn bộ thay đổi.
- `tm_course_competency` được cập nhật tại chỗ và giữ nguyên `id`, vì `tm_participation_registration.competency_id` của UC02 trỏ đến dòng này.

## Thuật toán tính năng lực

`tm_course.calculator_type` chọn cách tính, `tm_course.assessment_criteria` chứa tiêu chí và trọng số.

| `calculator_type` | Lớp |
|---|---|
| `SOFTWARE_ENGINEERING` | `SoftwareEngineeringCalculator` |
| `DATABASE` | `DatabaseCalculator` |
| `ARTIFICIAL_INTELLIGENCE` | `ArtificialIntelligenceCalculator` |

```java
public interface ICompetencyCalculator {
    CompetencyResult calculate(StudentProfile profile, AssessmentCriteria criteria);
}
```

Kỹ năng được coi là đã xác minh khi vừa có trong `skills` của hồ sơ, vừa có trong `verifiedSkills` của một minh chứng `VERIFIED`. Điểm còn thiếu không được thay bằng 0 hay giá trị giả, chỉ đánh dấu `hasMissingGrades: true`. `CompetencyResult` lưu dạng JSON trong `tm_course_competency.result`.

## Lỗi

Dùng `ProblemDetail` với `errorCode`, `fieldErrors` và `traceId`.

```json
{"type": "about:blank", "title": "Forbidden", "status": 403, "detail": "Bạn không quản lý học phần này", "instance": "/api/v1/courses/cs01/student-profiles/ensure", "errorCode": "MANAGER_NOT_ASSIGNED", "fieldErrors": [], "traceId": "a4d9f7"}
```

Lỗi chung: `401 UNAUTHENTICATED`, `403 ACCESS_DENIED` khi tài khoản không phải sinh viên gọi API của sinh viên.

## Giao diện cho UC02

UC02 chỉ đọc năng lực qua interface này, không dùng repository hoặc entity của UC01.

```java
public interface CourseCompetencyQuery {
    Optional<CourseCompetencyView> find(String courseId, String studentId);
    List<CourseCompetencyView> findAll(String courseId);
}

public record CourseCompetencyView(
        String competencyId, String courseId, String studentId,
        List<CompetencyScore> scores, boolean hasMissingGrades, Instant calculatedAt) {}

public record CompetencyScore(String code, double score) {}
```

## Kiểm thử

| Mã | Tình huống | Kết quả |
|---|---|---|
| P-T01 | Sửa kỹ năng hợp lệ | `200`, năng lực của mọi học phần đang học được tính lại |
| P-T02 | Gửi kèm điểm trong P02 | `400`, dữ liệu không đổi |
| P-T03 | Sinh viên chưa có hồ sơ mở P01 | `200`, danh sách rỗng, database không đổi |
| P-T04 | Cùng một kỹ năng, trước và sau khi xác minh | Điểm sau khi xác minh cao hơn |
| P-T05 | Dịch vụ xác minh lỗi | `201`, minh chứng ở trạng thái `PENDING` |
| P-T06 | Ghi database lỗi khi thêm minh chứng | Không còn dòng minh chứng và tệp mồ côi |
| P-T07 | Thiếu điểm | `hasMissingGrades: true`, không dùng điểm giả |
| P-T08 | Tính năng lực lỗi giữa giao dịch | Hồ sơ giữ nguyên dữ liệu cũ |
| P-T09 | Gọi M01 hai lần hoặc đồng thời | Mỗi sinh viên chỉ có một hồ sơ |
| P-T10 | Quản lý học phần khác gọi M01, M02 | `403 MANAGER_NOT_ASSIGNED` |
| P-T11 | Tính lại sau khi UC02 đã tham chiếu năng lực | `tm_course_competency.id` không đổi |
| P-T12 | Hai học phần dùng `calculator_type` khác nhau | Mỗi học phần dùng đúng lớp tính của mình |

## Khác với bản thiết kế API UC01–UC03

| Bản thiết kế API | Hợp đồng này |
|---|---|
| Duyệt hồ sơ theo học phần (P06, P07, P08), có version | Bỏ, vì sơ đồ xác minh tự động |
| Tải lại tệp minh chứng (P09) | Bỏ, vì sơ đồ chưa có thao tác đọc tệp |
| Hồ sơ nằm dưới `/courses/{courseId}` | Nằm ở `/student-profiles/me`, vì hồ sơ dùng chung |
| Kỹ năng có mức độ, kinh nghiệm là danh sách | Kỹ năng là danh sách tên, kinh nghiệm là văn bản |

## Cần chốt

1. **Vai trò duyệt của quản lý**: [README giao diện](../../frontend/README.md) còn ghi người phụ trách xác nhận hoặc yêu cầu bổ sung, trong khi sơ đồ không có bước này. Cần sửa một trong hai.
2. **Hồ sơ chưa xác nhận**: hướng dẫn nhóm yêu cầu kiểm tra trường hợp này. Đề xuất UC02 cho đăng ký khi đã có kết quả năng lực, dù còn kỹ năng chưa xác minh.
3. **Trọng số** của kỹ năng đã xác minh, kỹ năng tự khai và điểm; cấu trúc JSON của `assessment_criteria`.
4. **Thiếu điểm**: không có điểm nào, hay thiếu một môn mà tiêu chí yêu cầu.
5. **Dịch vụ AI** cho `AIEvidenceVerifier`. Khi chưa có, mọi minh chứng ở trạng thái `PENDING`.
6. **Giới hạn** độ dài và dung lượng tệp ở P02, P03.
