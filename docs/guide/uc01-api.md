# Hợp đồng API UC01 · Hồ sơ sinh viên và năng lực

Theo sơ đồ lớp và sơ đồ tuần tự UC01, dùng nguyên [schema](../schema.md), không cần migration V101. Đường dẫn và dữ liệu khớp với phần gọi API trong `frontend/src/live/Groups.tsx` của nhánh `feat/frontend-ui`.

## Nguyên tắc nghiệp vụ

- Mỗi sinh viên có **một hồ sơ dùng chung** cho mọi học phần. Mỗi học phần có một kết quả năng lực riêng cho sinh viên đó.
- Sửa hồ sơ có hiệu lực ngay, không qua bước quản lý duyệt.
- Minh chứng được xác minh tự động khi tải lên. Chỉ kỹ năng có minh chứng phù hợp mới được xác minh. Kỹ năng tự khai chưa xác minh có trọng số thấp hơn.
- Điểm lấy từ nguồn chính thức, sinh viên và quản lý không sửa được.
- Sau khi tạo hồ sơ, sửa hồ sơ, thêm minh chứng hoặc đồng bộ điểm, hệ thống tính lại năng lực cho mọi học phần sinh viên đang ghi danh.

## Quy ước

- Tiền tố `/api`. JSON dùng camelCase, thời gian ISO-8601 UTC.
- ID là UUID lưu dạng `text`. `studentId` là `tm_student.id`, không phải `tm_user.id` hay `memberId` (`tm_team_member.id`, thuộc UC02).
- Người thực hiện là `java.security.Principal` của request, `getName()` trả về `tm_user.id`. Phần đăng nhập chung phải gán giá trị này. Không nhận danh tính từ body hoặc query.
- **Quản lý** là `tm_course.manager_id` của đúng học phần. Giảng viên (`instructor_id`) không mặc nhiên có quyền này.
- Dữ liệu ghi vào hồ sơ chỉ gồm `skills` và `experience`. Trường khác trong body, ví dụ điểm, không được đọc.

## Danh mục API

| Phương thức và đường dẫn | Quyền | Bước tuần tự | Việc |
|---|---|---|---|
| `GET /profile` | Sinh viên | 9–10 | Xem hồ sơ, điểm và minh chứng |
| `PUT /profile` | Sinh viên | 11–17 | Sửa kỹ năng và kinh nghiệm |
| `POST /profile/evidence` | Sinh viên | 18–26 | Tải minh chứng |
| `POST /profile/sync` | Sinh viên | 27–30 | Đồng bộ điểm của mình |
| `GET /courses/{courseId}/competency` | Sinh viên của học phần | 42–43 | Xem năng lực theo học phần |
| `POST /courses/{courseId}/profiles` | Quản lý học phần | 1–8, 27–30 | Tạo hồ sơ và đồng bộ điểm cho cả học phần |

Các bước 31–41 (tính lại năng lực) chạy bên trong bốn thao tác ghi, không có API riêng.

### `GET /profile`

```json
{
  "profile": {"skills": ["Java", "SQL"], "experience": "Xây REST API"},
  "grades": [{"courseCode": "IT1110", "semester": "20251", "score": 8.5, "credits": 4}],
  "evidence": [{"id": "ev001", "description": "Chứng chỉ Java", "verificationStatus": "VERIFIED", "verifiedSkills": ["Java"], "verifiedAt": "2026-12-07T08:20:00Z"}]
}
```

Chưa có hồ sơ thì các danh sách rỗng và `experience` là `null`. Request này không ghi dữ liệu.

### `PUT /profile`

Body `{"skills": ["Java"], "experience": "..."}`, trả về như `GET /profile`.

- `skills` bắt buộc, có thể rỗng, tối đa 30 mục, mỗi mục tối đa 100 ký tự. Hệ thống cắt khoảng trắng, bỏ mục trống và mục trùng (không phân biệt hoa thường).
- `experience` không bắt buộc, tối đa 5000 ký tự.

### `POST /profile/evidence`

`multipart/form-data` gồm `file` và `description` (không bắt buộc, tối đa 500 ký tự). Trả `201` với một phần tử như trong `evidence` ở trên.

| `verificationStatus` | Ý nghĩa |
|---|---|
| `PENDING` | Chưa xác minh được, ví dụ chưa có dịch vụ AI hoặc dịch vụ lỗi. Minh chứng vẫn được lưu |
| `VERIFIED` | Xác minh được ít nhất một kỹ năng, liệt kê trong `verifiedSkills` |
| `REJECTED` | Nội dung không chứng minh được kỹ năng nào |

- Nhận PDF, PNG, JPEG, tối đa 8 MB. Kiểm tra theo nội dung tệp, không theo tên hoặc header.
- Tệp lưu trong `data/evidence/` (đổi bằng `teammatch.evidence-dir`) với tên do server sinh.
- Lưu tệp và gọi `IEvidenceVerifier` **trước** khi mở giao dịch, để không giữ kết nối database trong lúc chờ. Nếu ghi database lỗi thì xóa tệp vừa lưu.

### `GET /courses/{courseId}/competency`

```json
{"status": "READY", "scores": [{"code": "BACKEND", "score": 0.82}], "hasMissingGrades": false, "calculatedAt": "2026-12-07T08:20:00Z"}
```

`score` từ 0 đến 1. Chưa có kết quả: `status: "NOT_READY"`, `scores: []`, `calculatedAt: null`.

### `POST /courses/{courseId}/profiles`

Không có body. Mỗi sinh viên là một giao dịch riêng, gọi lại nhiều lần không tạo hồ sơ trùng. Trả `{"totalStudents": 45, "createdProfiles": 12}`.

## Xử lý bên trong

- Mọi thao tác ghi đều tạo hồ sơ nếu chưa có. Hai yêu cầu cùng lúc vẫn chỉ tạo một hồ sơ, nhờ `unique (student_id)` và thao tác `insertIfAbsent`.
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

Ba lớp hiện dùng chung công thức `WeightedCompetencyCalculator`, chỉ khác tiêu chí của từng học phần. Ghi đè `score()` khi một học phần cần cách tính riêng.

```json
{"skillWeight": 0.6, "gradeWeight": 0.4, "selfDeclaredCredit": 0.5,
 "competencies": [{"code": "BACKEND", "skills": ["Java", "SQL"], "courseCodes": ["IT1110"]}]}
```

- Điểm kỹ năng là trung bình các kỹ năng yêu cầu: đã xác minh tính 1, tự khai tính `selfDeclaredCredit`, không có tính 0.
- Có điểm môn liên quan: `skillWeight × kỹ năng + gradeWeight × điểm trung bình / 10`. Không có điểm nào: chỉ dùng điểm kỹ năng.
- Môn học lại lấy lần có điểm cao nhất, trung bình theo tín chỉ.
- `calculator_type` hoặc `assessment_criteria` không hợp lệ thì bỏ qua học phần đó và ghi log, sinh viên vẫn lưu được hồ sơ.

Kỹ năng được coi là đã xác minh khi vừa có trong `skills` của hồ sơ, vừa có trong `verifiedSkills` của một minh chứng `VERIFIED`. Thiếu điểm của bất kỳ môn nào trong tiêu chí thì đánh dấu `hasMissingGrades: true`. `CompetencyResult` lưu dạng JSON trong `tm_course_competency.result`.

## Lỗi

Service ném `ResponseStatusException` với mã HTTP và thông báo tiếng Việt. Frontend hiện đọc thông báo ở trường `error`, phần xử lý lỗi chung cần trả đúng trường này.

| Mã | Trường hợp |
|---|---|
| 400 | Dữ liệu sai định dạng hoặc quá giới hạn, thiếu tệp |
| 401 | Chưa đăng nhập |
| 403 | Không phải sinh viên, không thuộc học phần hoặc không quản lý học phần |
| 404 | Không có học phần |
| 413, 415 | Tệp quá 8 MB, sai loại |

## Giao diện cho UC02

UC02 chỉ đọc năng lực qua interface này, không dùng repository hoặc entity của UC01.

```java
public interface CourseCompetencyQuery {
    Optional<CourseCompetencyView> find(String courseId, String studentId);
    List<CourseCompetencyView> findAll(String courseId);
}

public record CourseCompetencyView(
        String competencyId, String courseId, String studentId,
        List<CompetencyScore> scores, boolean hasMissingGrades,
        boolean profileComplete, Instant calculatedAt) {}

public record CompetencyScore(String code, double score) {}
```

`profileComplete` là `true` khi hồ sơ có ít nhất một kỹ năng. UC02 dùng trường này để kiểm tra hồ sơ đủ điều kiện.

## Kiểm thử

| Mã | Tình huống | Kết quả |
|---|---|---|
| P-T01 | Sửa kỹ năng hợp lệ | `200`, năng lực của mọi học phần đang học được tính lại |
| P-T02 | Gửi kèm điểm khi sửa hồ sơ | Điểm không đổi |
| P-T03 | Sinh viên chưa có hồ sơ xem hồ sơ | `200`, danh sách rỗng, database không đổi |
| P-T04 | Cùng một kỹ năng, trước và sau khi xác minh | Điểm sau khi xác minh cao hơn |
| P-T05 | Dịch vụ xác minh lỗi | `201`, minh chứng ở trạng thái `PENDING` |
| P-T06 | Ghi database lỗi khi thêm minh chứng | Không còn dòng minh chứng và tệp mồ côi |
| P-T07 | Thiếu điểm | `hasMissingGrades: true`, không dùng điểm giả |
| P-T08 | Tính năng lực lỗi giữa giao dịch | Hồ sơ giữ nguyên dữ liệu cũ |
| P-T09 | Tạo hồ sơ cho học phần hai lần | Mỗi sinh viên chỉ có một hồ sơ |
| P-T10 | Quản lý học phần khác tạo hồ sơ | `403` |
| P-T11 | Tính lại sau khi UC02 đã tham chiếu năng lực | `tm_course_competency.id` không đổi |
| P-T12 | Hai học phần dùng `calculator_type` khác nhau | Mỗi học phần dùng đúng lớp tính của mình |

## Khác với bản thiết kế API UC01–UC03

| Bản thiết kế API | Hợp đồng này |
|---|---|
| Duyệt hồ sơ theo học phần (P06, P07, P08), có version | Bỏ, vì sơ đồ xác minh tự động |
| Tải lại tệp minh chứng (P09) | Bỏ, vì sơ đồ chưa có thao tác đọc tệp |
| `/api/v1/courses/{courseId}/student-profiles/...`, lỗi `ProblemDetail` | `/api/profile`, lỗi có trường `error`, theo giao diện đã dựng |
| Kỹ năng có mức độ, kinh nghiệm là danh sách | Kỹ năng là danh sách tên, kinh nghiệm là văn bản |

## Cần chốt

1. **Vai trò duyệt của quản lý**: [README giao diện](../../frontend/README.md) còn ghi người phụ trách xác nhận hoặc yêu cầu bổ sung, trong khi sơ đồ và màn hình đã dựng không có bước này.
2. **Tiêu chí trong dữ liệu gốc**: `assessment_criteria` và `calculator_type` của học phần phải theo cấu trúc ở trên.
3. **Dịch vụ AI** cho `IEvidenceVerifier`. Khi chưa có, mọi minh chứng ở trạng thái `PENDING`.
4. **Cấu hình chung**: đặt `spring.servlet.multipart.max-file-size` và `max-request-size` lớn hơn 8 MB, vì mặc định của Spring Boot là 1 MB và 10 MB.
