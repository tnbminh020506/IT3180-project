# IT3180-project · TeamMatch

Khung Spring Boot 4.2.0, Java 25, một dự án Maven theo ProjectManagement. Mỗi UC là một package trong core, có thư mục kiểm thử và màn hình tương ứng. Chưa có lớp khởi động, migration hoặc ứng dụng frontend để chạy.

[Schema PostgreSQL](docs/schema.md) · [Thiết kế giao diện](frontend/README.md)

| UC | Nghiệp vụ | Backend | Kiểm thử | Giao diện |
|---|---|---|---|---|
| UC01 | Hồ sơ sinh viên và năng lực | [uc01profile](src/main/java/vn/edu/hust/projectmanagement/core/uc01profile) | [Test](src/test/java/vn/edu/hust/projectmanagement/core/uc01profile) | [UI](frontend/src/features/uc01profile) |
| UC02 | Đăng ký và thành lập nhóm | [uc02formation](src/main/java/vn/edu/hust/projectmanagement/core/uc02formation) | [Test](src/test/java/vn/edu/hust/projectmanagement/core/uc02formation) | [UI](frontend/src/features/uc02formation) |
| UC03 | Đăng ký đề tài và tạo dự án | [uc03topic](src/main/java/vn/edu/hust/projectmanagement/core/uc03topic) | [Test](src/test/java/vn/edu/hust/projectmanagement/core/uc03topic) | [UI](frontend/src/features/uc03topic) |
| UC04 | Kế hoạch, phân công và báo cáo nhiệm vụ | [uc04work](src/main/java/vn/edu/hust/projectmanagement/core/uc04work) | [Test](src/test/java/vn/edu/hust/projectmanagement/core/uc04work) | [UI](frontend/src/features/uc04work) |
| UC05 | Theo dõi và duyệt tiến độ | [uc05progress](src/main/java/vn/edu/hust/projectmanagement/core/uc05progress) | [Test](src/test/java/vn/edu/hust/projectmanagement/core/uc05progress) | [UI](frontend/src/features/uc05progress) |
| UC06 | Đánh giá chéo thành viên | [uc06review](src/main/java/vn/edu/hust/projectmanagement/core/uc06review) | [Test](src/test/java/vn/edu/hust/projectmanagement/core/uc06review) | [UI](frontend/src/features/uc06review) |
| UC07 | Tổng kết, công bố điểm và phúc khảo | [uc07grades](src/main/java/vn/edu/hust/projectmanagement/core/uc07grades) | [Test](src/test/java/vn/edu/hust/projectmanagement/core/uc07grades) | [UI](frontend/src/features/uc07grades) |

core/shared dành cho tài khoản, học phần và ghi danh. UC04 quản lý nhiệm vụ, UC05 tham chiếu cùng nhiệm vụ để theo dõi tiến độ. Các phiên bản Flyway dùng chung src/main/resources/db/migration.

[Hướng dẫn làm việc nhóm](docs/guide/README.md)
