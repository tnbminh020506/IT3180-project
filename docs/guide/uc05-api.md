# UC05 · Hợp đồng API tiến độ

Chủ UC: C. Code nằm ở `core/uc05progress`. Đường dẫn và luật giữ giống `ProjectManagementBackend`, có một thay đổi: **nhận xét tiến độ** theo sơ đồ UC (chi tiết ở mục Luật).

## ID và trạng thái

| Tên | Ý nghĩa |
|---|---|
| `memberId` | `tm_team_member.id`. Dùng cho `updated_by` và `leader_id`. Đây **không phải** `studentId` |
| `user` | `tm_user.id`. Dùng cho `tm_progress_comment.author_id` (là giảng viên) |
| `reportedStatus` | `NOT_STARTED` · `IN_PROGRESS` · `DONE` |
| `approvalStatus` | `OPEN` · `PENDING` (đã báo DONE, chờ duyệt) · `APPROVED` (trạng thái cuối) |
| `version` | Khóa lạc quan của `tm_task`. Mỗi lần ghi thành công tăng 1 |

## Endpoint

| Phương thức | Đường dẫn | Vai trò | Body / tham số | Trả về |
|---|---|---|---|---|
| POST | `/api/tasks/{id}/updates?version=` | Người được giao, đã nhận và còn hiệu lực | `{status, note?, result?, percentage?}` | `{task, update}` |
| POST | `/api/tasks/{id}/approve?version=&updateId=` | Trưởng nhóm | — | `task` |
| GET | `/api/projects/{p}/progress` | Thành viên nhóm, GV phụ trách, QL học phần | — | `{summary:{total, completed, overdue[]}, comments[]}` |
| POST | `/api/projects/{p}/comments` | **Chỉ GV phụ trách** | text thuần | `comment` |
| GET | `/api/projects/{p}/tasks?filter=mine` | Thành viên | — | `task[]` (route của UC04, xem phần Phụ thuộc) |
| GET | `/api/projects/{p}/tasks?filter=pending` | Trưởng nhóm | — | `[{task, latest}]` (route của UC04) |
| GET | `/api/tasks/{id}` | Thành viên, GV | — | `{task, assignment, updates[]}` (route của UC04) |

## Luật

- Chỉ người được giao, đã accept và chưa kết thúc mới được cập nhật. Task phải chưa APPROVED, dự án phải ACTIVE, `version` phải khớp.
- `percentage` để trống hoặc trong khoảng 0–100. Báo `DONE` thì `approvalStatus` thành `PENDING`; báo trạng thái khác thì thành `OPEN`.
- Trưởng nhóm duyệt **bản cập nhật mới nhất** khi task đang `PENDING`. Mỗi `update_id` chỉ được duyệt một lần. Giống code cũ, trưởng nhóm được duyệt cả task của chính mình.
- Quá hạn nghĩa là chưa `APPROVED` và `deadline < now`. Task đã duyệt không bao giờ tính là quá hạn.
- Nhận xét: GV phụ trách viết khi dự án còn ACTIVE. Thành viên nhóm, GV và QL đọc trong `progress`. Đây là thay đổi so với code cũ, vốn cho cả trưởng nhóm viết nhận xét nhưng chỉ GV và trưởng nhóm được xem.

## Lỗi

| Mã | Khi nào |
|---|---|
| 400 | Thiếu `status` hoặc nhận xét rỗng |
| 403 | Sai người hoặc sai vai trò |
| 404 | Không có task |
| 409 | Sai `version`, task đã duyệt, sai trạng thái, `percentage` ngoài 0–100, duyệt sai bản hoặc task chưa `PENDING`, dự án đã kết thúc |

## Ví dụ

```http
POST /api/tasks/t1/updates?version=1
{"status":"DONE","percentage":100,"note":"Đã kiểm thử"}

200 {"task":{"id":"t1","version":2,"reportedStatus":"DONE","approvalStatus":"PENDING",...},
     "update":{"id":"u9","taskId":"t1","updatedBy":"mB",...}}

POST /api/tasks/t1/approve?version=2&updateId=u9   (trưởng nhóm)
200 {"id":"t1","version":3,"approvalStatus":"APPROVED",...}
```

## Phụ thuộc (interface trong `uc05progress`, người khác implement)

| Interface | Ai implement | Nội dung |
|---|---|---|
| `ITaskProgressPort` | B (UC04) | `find`, `writable(id, version)` (khóa dòng, dự án ACTIVE, đúng version, chưa APPROVED, nếu không thì 409), `current(id)` (phân công có `finished_at` null), `byProject`, `byMember`, `save(id, version, reported, approval)` (khóa lạc quan, trả version mới) |
| `IProjectAccessReader` | Người giữ `core/shared`, dùng dữ liệu UC02 và UC03 | `user()`, `member(project)`, `isTeamLeader`, `isInstructor`, `isManager`, `isActive` |
| `IProjectProgressReader` | C cung cấp | D (UC07) gọi `read(project, at)` để chốt nguồn điểm |
