# Hợp đồng API UC02 · Đăng ký và thành lập nhóm

Theo sơ đồ lớp và sơ đồ tuần tự UC02, dùng nguyên [schema](../schema.md), không cần migration V102. Đường dẫn và dữ liệu khớp với `frontend/src/live/` của nhánh `feat/frontend-ui`. Phụ thuộc [UC01](uc01-api.md) qua `CourseCompetencyQuery`.

## Nguyên tắc nghiệp vụ

- Mỗi sinh viên có một đăng ký trong một đợt. Chỉ đăng ký, đổi nguyện vọng hoặc đổi nhóm khi đợt còn mở và chưa chốt.
- Cần có năng lực của học phần và hồ sơ có ít nhất một kỹ năng thì mới đăng ký được.
- Sinh viên có thể lập đơn nhóm. Khi xếp nhóm, thành viên cùng một đơn luôn ở cùng nhóm.
- Phương án chỉ là gợi ý. Quản lý sửa được mọi phân bổ và là người duy nhất được chốt.
- Chốt xong, mỗi sinh viên thuộc tối đa một nhóm. Người chưa xếp được nằm trong danh sách chờ.
- Nhóm trưởng do thành viên ghi nhận **sau khi chốt**, chỉ ghi nhận được một lần.

## Quy ước

Như [UC01](uc01-api.md): tiền tố `/api`, danh tính từ `Principal`, lỗi ném bằng `ResponseStatusException`. `400` là dữ liệu sai, `403` là không có quyền, `404` là không tìm thấy, `409` là sai trạng thái, hết hạn hoặc sai phiên bản.

`GET /rounds/{id}/directory` dùng tên trường dạng `snake_case` vì giao diện đang đọc như vậy. Các API khác dùng camelCase.

## Danh mục API

| Phương thức và đường dẫn | Quyền | Việc |
|---|---|---|
| `POST /courses/{courseId}/rounds` | Quản lý | Mở đợt: `{"from", "until", "size"}` |
| `GET /courses/{courseId}/rounds` | Người thuộc học phần | `{"formation": [...], "topics": [...]}` |
| `PUT /rounds/{roundId}/criteria?size=` | Quản lý | Đổi quy mô nhóm khi chưa chốt |
| `GET /rounds/{roundId}/directory` | Người thuộc học phần | Danh sách đăng ký, đơn nhóm và trạng thái chốt |
| `POST /rounds/{roundId}/registration` | Sinh viên | Đăng ký: `{"role", "preference", "topicId"}` |
| `PUT /rounds/{roundId}/registration` | Sinh viên | Đổi nguyện vọng, body như trên |
| `POST /rounds/{roundId}/applications` | Sinh viên | Lập đơn: `{"roles": {"studentId": "vai trò"}, "additionalCriteria", "choice": {"topicId"} hoặc {"proposal"}}` |
| `PUT /rounds/{roundId}/application/{applicationId}` | Sinh viên | Tham gia hoặc chuyển sang đơn khác |
| `POST /applications/{applicationId}/representative` | Thành viên đơn | Nhận làm đại diện khi đơn không còn đại diện |
| `GET /applications/{applicationId}/candidates` | Thành viên đơn, quản lý | Gợi ý người phù hợp |
| `POST /rounds/{roundId}/plans` | Quản lý | Ghép nhóm tự động, thay bản nháp cũ |
| `GET /rounds/{roundId}/plans` | Quản lý | Các phương án của đợt |
| `GET /plans/{planId}` | Quản lý | `{"plan", "allocations", "registrations", "errors"}` |
| `PATCH /plans/{planId}?version=` | Quản lý | Sửa phân bổ: `{"registrationId": "tên nhóm" hoặc null}` |
| `POST /plans/{planId}/finalize?version=` | Quản lý | Chốt, trả về danh sách nhóm |
| `POST /teams/{teamId}/leader?student=` | Thành viên nhóm | Ghi nhận nhóm trưởng |

## Phiên bản và đồng thời

- Phương án mới có `version` 0, mỗi lần sửa tăng 1. Sửa hoặc chốt với `version` cũ nhận `409`.
- Mọi thao tác ghi đều khóa dòng `tm_team_formation_round` trước. Hai yêu cầu chốt đồng thời thì một yêu cầu thành công, một nhận `409`. Unique index `where status='FINAL'` là lớp bảo vệ thứ hai.
- Trạng thái phương án: `DRAFT`, `REPLACED` (bản nháp đã bị thay) và `FINAL`.

## Điều kiện chốt

`errors` của `GET /plans/{planId}` liệt kê các lỗi. Chỉ chốt được khi danh sách này rỗng, và hệ thống kiểm tra lại lúc chốt:

1. Phương án bao phủ đúng mọi đăng ký hiện có, có ít nhất một nhóm.
2. Mỗi nhóm có đúng `size` người và đủ các vai trò bắt buộc trong `criteria.requiredRoles` (có thể bỏ trống).
3. Thành viên cùng một đơn ở cùng nhóm, mỗi nhóm có tối đa một đơn.

Nhóm có đơn thì dùng lại `application_id` đó, nhóm chưa có thì hệ thống tạo đơn mới không có đại diện. Phương án, nhóm, thành viên và thông báo được ghi trong cùng giao dịch.

## Ghép nhóm tự động

`CriteriaBasedMatching` bổ sung người cho các đơn trước, sau đó ghép người còn lại. Mỗi lượt chọn người theo thứ tự ưu tiên: vai trò bắt buộc còn thiếu, vai trò nhóm chưa có, cùng đề tài quan tâm, năng lực trung bình gần với mặt bằng chung. Không đủ người cho một nhóm thì chuyển sang danh sách chờ. Cùng dữ liệu luôn cho cùng kết quả.

Gợi ý ứng viên đi qua `IFitAnalyzer`. Bản hiện tại chấm theo quy tắc. Khi có `LLMAdapter`, khai báo thêm một bean cùng kiểu là đủ. Phân tích lỗi thì trả danh sách rỗng, không ảnh hưởng đăng ký.

## Bàn giao cho UC03

- UC03 cài đặt `TopicChoiceGateway` để nhận `choice` khi lập đơn. Khi chưa có, đơn vẫn được tạo và `choice` trả về `null`, sinh viên chọn đề tài sau.
- Đề tài hết chỗ thì trả về đối tượng có `status: "FULL"`, không ném lỗi, để đơn nhóm không bị hủy theo.
- UC03 dùng `tm_team_application.id`, `tm_project_team.id` và `tm_team_member.id`. `memberId` khác `studentId`.
- Danh bạ và danh sách đợt chỉ đọc các bảng của UC03 để hiển thị, không ghi.

## Kiểm thử

| Mã | Tình huống | Kết quả |
|---|---|---|
| T-T01 | Đăng ký lần đầu rồi đăng ký lại | Một đăng ký, lần hai nhận `409` |
| T-T02 | Đổi nguyện vọng trong hạn | Không tạo đăng ký thứ hai |
| T-T03 | Đăng ký ngoài hạn hoặc sau khi chốt | `409` |
| T-T04 | Hồ sơ chưa có kỹ năng hoặc chưa có năng lực | `409` |
| T-T05 | Đại diện chuyển sang đơn khác | Đơn cũ không còn đại diện, chỉ thành viên còn lại nhận thay được |
| T-T06 | Nhóm sai quy mô, thiếu vai trò, tách đơn | Có lỗi tương ứng, không chốt được |
| T-T07 | Phân tích ứng viên lỗi | Danh sách rỗng |
| T-T08 | Chốt hai lần hoặc sai phiên bản | Lần sau nhận `409`, không sinh nhóm trùng |
| T-T09 | Sinh viên chưa xếp được | Không thuộc nhóm nào, nhận thông báo chờ |
| T-T10 | Người không quản lý học phần xếp hoặc chốt nhóm | `403` |
| T-T11 | Ghi nhận nhóm trưởng | Người ngoài nhóm nhận `403`, lần hai nhận `409` |

## Cần chốt

1. **Đăng ký hộ**: giao diện cho phép người lập đơn khai cả vai trò của bạn cùng nhóm, nên hệ thống tạo đăng ký thay cho người đó. Cần quyết định có cần họ xác nhận không.
2. **Quy mô**: hiện mỗi nhóm phải đúng `size` người. Nếu muốn cho phép khoảng từ ít nhất đến nhiều nhất thì cần thêm trường vào `criteria`.
