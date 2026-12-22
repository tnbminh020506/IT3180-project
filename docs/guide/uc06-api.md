# UC06 · Hợp đồng API đánh giá chéo

Chủ UC: C. Code nằm ở `core/uc06review`. Đường dẫn và luật giữ giống `ProjectManagementBackend`. Có một sửa nhỏ ở cách tính trung bình, ghi ở phần Công thức.

## ID và trạng thái

| Tên | Ý nghĩa |
|---|---|
| `memberId` | `tm_team_member.id`. Dùng cho `sender_id`, `recipient_id`, `member_id`. Đây **không phải** `studentId` |
| Đợt `status` | `OPEN` → `AGGREGATED` → `CONFIRMED` |
| `scores` | Object `{criterionId: điểm}` |

## Endpoint

| Phương thức | Đường dẫn | Vai trò | Body | Trả về |
|---|---|---|---|---|
| POST | `/api/projects/{p}/reviews` | GV phụ trách | `{from, until, criteria:[{name, required, maxScore, weight?}]}` | `round` |
| GET | `/api/projects/{p}/reviews` | GV, thành viên | — | `round[]` |
| GET | `/api/reviews/{id}/form` | Thành viên | — | `{round, criteria, recipients, submitted, details}`, chỉ phiếu của chính mình |
| POST | `/api/reviews/{id}/form` | Thành viên | `[{recipient, scores, comment?}]` | — |
| PUT | `/api/reviews/{id}/form` | Người đã gửi phiếu | `{recipient, scores, comment?}` | — |
| GET | `/api/reviews/{id}` | GV | — | `{round, criteria, forms, scores, results, parts, missing}` |
| POST | `/api/reviews/{id}/close` | GV | — | Đóng sớm: `closed_at = now` |
| POST | `/api/reviews/{id}/aggregate` | GV | — | `result[]` |
| POST | `/api/reviews/{id}/confirm` | GV | — | Ghi `tm_final_review` |

## Luật

- **Mở đợt:** `from < until` và `until > now`. Dự án ACTIVE. Có ít nhất một tiêu chí, tên không trùng (không phân biệt hoa thường). `maxScore > 0`, `weight > 0` (mặc định 1).
- **Gửi phiếu:**
  - Kiểm hạn trước tiên: đợt đang `OPEN` và `openedAt ≤ now < closedAt`.
  - Người nhận phải cùng nhóm và khác người gửi.
  - Mỗi cặp người gửi, người nhận chỉ có một phiếu.
  - Phải chấm đủ tiêu chí bắt buộc. Không có tiêu chí lạ. Điểm trong khoảng `0 ≤ điểm ≤ maxScore`.
  - Một lô phiếu là một transaction: một phiếu lỗi thì cả lô bị từ chối.
- **Sửa phiếu:** chỉ phiếu đã gửi, khi đợt còn trong hạn, với cùng các kiểm tra điểm như trên.
- **Tổng hợp:** do GV bấm, khi đợt `OPEN` và `now ≥ closedAt`. Mỗi đợt chỉ tổng hợp một lần.
- **Xác nhận:**
  - Đợt phải ở `AGGREGATED`. Gọi lại khi đã `CONFIRMED` thì không làm gì.
  - Số kết quả phải bằng số thành viên.
  - Mỗi `(project, member)` chỉ có một kết quả chốt, nên xác nhận đợt thứ hai trong cùng dự án trả 409 và đợt đó vẫn giữ `AGGREGATED`.
  - Giống code cũ, đợt vẫn được xác nhận khi có `aggregateScore = null`. Khi đó UC07 sẽ báo thiếu đánh giá chéo lúc tổng kết.

## Công thức

Ký hiệu: `S` là tập điểm tiêu chí `c` trong các phiếu mà thành viên `m` nhận được.

- `mean_c = round2(mean(S))`. Bằng `null` nếu `S` rỗng: **thiếu phiếu không tính là 0**.
  - Điểm được sắp xếp trước khi cộng. Code cũ dùng `average()` theo thứ tự dòng trong DB, nên ở mốc .xx5 kết quả lệch 0,01 tùy thứ tự. Ví dụ [2.27, 8.86, 0.34, 7.15] ra 4,65, còn [7.15, 8.86, 0.34, 2.27] ra 4,66.
- `aggregate = round2( Σ w_c·10·mean_c/max_c / Σ w_c )`, chỉ tính trên các tiêu chí có mean. Nếu không tiêu chí nào có mean thì `null`. Kết quả nằm trong khoảng 0–10.
- `received_count` là số phiếu `m` nhận được. `expected_review_count = n − 1`. `missing` là các cặp chưa gửi, tổng số cặp cần có là n(n−1).
- Ví dụ:
  - Trọng số 3 và 1, thang 5, điểm 5 và 3 → `(30 + 6)/4 = 9`.
  - Thang 10, a chấm b 8, b chấm a 6 → a = 6, b = 8.

## Lỗi

| Mã | Khi nào |
|---|---|
| 400 | Thiếu dữ liệu: tên tiêu chí, người nhận, body |
| 403 | Không phải GV, không cùng nhóm, tự chấm |
| 404 | Không có đợt |
| 409 | Sai hạn, ngoài hạn, phiếu trùng hoặc chưa có, thiếu hay sai tiêu chí, điểm ngoài thang, chưa đóng, đã tổng hợp, chưa tổng hợp, thiếu kết quả, đã có bản chốt khác, dự án đã kết thúc |

## Phụ thuộc

| Interface | Ai implement | Nội dung |
|---|---|---|
| `IProjectAccessReader` | Người giữ `core/shared`, dùng dữ liệu UC02 và UC03 | `member(project)`, `isInstructor`, `isActive`, `members(project)` trả `[{id, studentId, fullName}]` |
| `IReviewResultReader` | C cung cấp | D (UC07) gọi `readFinal(project, at)` |
