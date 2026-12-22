# Làm việc song song trên TeamMatch

Xem [đường dẫn từng module](../../README.md), [bảng dữ liệu](../schema.md) và [màn hình](../../frontend/README.md).

## Phân công 4 thành viên

A–D tương ứng với thứ tự phân công. **Trưởng nhóm là người duy nhất merge vào main và xử lý conflict** cho cả backend và frontend.

| Thành viên | Phạm vi | Bàn giao |
|---|---|---|
| A | UC01 + UC02 | Hồ sơ, năng lực và thành lập nhóm. Cung cấp mã đơn, nhóm và thành viên cho B. |
| B | UC03 + UC04 | Đề tài, dự án và nhiệm vụ. Cung cấp danh mục đề tài cho A, dự án cho C và D, phân công và phiên bản nhiệm vụ cho C. |
| C | UC05 + UC06 | Tiến độ và đánh giá chéo. Cung cấp tiến độ đã duyệt và kết quả đánh giá đã xác nhận cho D. |
| D | UC07 + giao diện UC01–UC07 | Tổng kết, điểm và phúc khảo. Dựng giao diện cả 7 UC đúng thiết kế đã chốt. D tự nối API cho UC07. |

## Tên nhánh và phần việc của từng thành viên

Mỗi dòng là một nhánh và một PR vào `main`. Nhánh UC gồm backend, test, tài liệu API, migration nếu có và phần nối API thật vào màn hình. Nhánh giao diện của D dùng dữ liệu mẫu để các thành viên có thể làm backend song song.

| Người | Tên nhánh | Kết quả cần bàn giao |
|---|---|---|
| A | `feat/uc01-profile` | Hồ sơ, minh chứng, năng lực và nối API UC01 |
| A | `feat/uc02-formation` | Đăng ký, lập và chốt nhóm, nối API UC02 |
| B | `feat/uc03-topic` | Đăng ký, đề xuất, chốt đề tài, tạo dự án và nối API UC03 |
| B | `feat/uc04-work` | Kế hoạch, phân công, báo cáo nhiệm vụ và nối API UC04 |
| C | `feat/uc05-progress` | Cập nhật, duyệt tiến độ, theo dõi quá hạn và nối API UC05 |
| C | `feat/uc06-review` | Đánh giá chéo, tổng hợp, xác nhận và nối API UC06 |
| D | `feat/uc07-grades` | Tổng kết, công bố điểm, phúc khảo và nối API UC07 |
| D | `feat/frontend-ui` | Dựng giao diện UC01–UC07 theo thiết kế, gồm router, CSS, thành phần chung và dữ liệu mẫu |

Ví dụ A bắt đầu UC01 từ thư mục gốc repo khi không còn thay đổi chưa lưu. Các thành viên khác thay `feat/uc01-profile` bằng tên nhánh tương ứng trong bảng.

```bash
git switch main
git pull --ff-only origin main
git switch -c feat/uc01-profile
```

Sau khi commit, chạy `git push -u origin feat/uc01-profile` rồi mở PR vào `main`. Nếu nhánh đã có trên máy, dùng `git switch feat/uc01-profile` để tiếp tục. Khi bắt đầu UC thứ hai, quay lại `main` và cập nhật trước khi tạo nhánh mới.

Nếu phần nối API phụ thuộc vào giao diện chưa merge, ghi rõ PR giao diện trong PR của UC. Trưởng nhóm merge giao diện trước và xử lý conflict nếu có. Chủ UC kiểm tra lại với giao diện thật trước khi trưởng nhóm merge PR của UC.

## Phạm vi từng UC

Mỗi chủ UC phụ trách backend, dữ liệu, hợp đồng API, nối API vào giao diện và kiểm thử toàn bộ luồng của UC mình.

### Phân chia công việc trong frontend

**D chỉ dựng giao diện theo đúng thiết kế đã chốt** cho cả 7 UC, gồm bố cục, thành phần hiển thị, CSS và điều hướng. D dùng dữ liệu mẫu để kiểm tra các trạng thái đã thiết kế. Nếu cần thay đổi thiết kế, thống nhất với nhóm trước khi sửa.

**Ai phụ trách UC nào thì tự nối API cho UC đó**, kể cả phần gọi API từ frontend.

| Người nối API | UC | Thư mục trong `frontend/src/features/` |
|---|---|---|
| A | UC01, UC02 | `uc01profile`, `uc02formation` |
| B | UC03, UC04 | `uc03topic`, `uc04work` |
| C | UC05, UC06 | `uc05progress`, `uc06review` |
| D | UC07 | `uc07grades` |

Trong mỗi module, tách file theo trách nhiệm để tránh sửa cùng một file.

- D giữ `ui/` và dữ liệu mẫu. D bàn giao danh sách dữ liệu màn hình cần nhận và sự kiện người dùng như tải danh sách, lưu hoặc xác nhận.
- Chủ UC giữ `api/` và file kết nối `container.tsx`. Chủ UC gọi API, chuyển phản hồi thành dữ liệu cho màn hình, nối sự kiện với thao tác backend và xử lý trạng thái đang tải, rỗng, thành công và lỗi.
- D giữ router, CSS và thành phần giao diện dùng chung. Thống nhất trước tên và đường dẫn của container để D khai báo route một lần. Nếu thiếu trường hoặc sự kiện, chủ UC trao đổi với D để cập nhật giao diện thay vì cùng sửa file hiển thị.

### Đường dẫn từng module

- Backend ở `src/main/java/vn/edu/hust/projectmanagement/core/<module>/`.
- Test ở `src/test/java/vn/edu/hust/projectmanagement/core/<module>/`.
- React ở `frontend/src/features/<module>/`.

| Module | Việc cần hoàn thành | Dữ liệu bàn giao và ca kiểm thử |
|---|---|---|
| uc01profile | Hồ sơ, điểm nguồn, minh chứng, xác nhận và tổng hợp năng lực | UC02 đọc năng lực theo sinh viên và học phần. Kiểm tra hồ sơ chưa xác nhận. |
| uc02formation | Đăng ký, nguyện vọng, phương án, chốt nhóm và trưởng nhóm | UC03 dùng mã đơn, nhóm và thành viên. Kiểm tra hai yêu cầu chốt đồng thời. |
| uc03topic | Kho đề tài, đăng ký, đề xuất, phản hồi và tạo dự án | UC02 đọc danh mục đề tài. UC04–07 dùng mã dự án và nhóm. Thử chốt đề tài khi nhóm chưa chốt và ngược lại, tránh tạo hai dự án. |
| uc04work | Kế hoạch, nhiệm vụ, nhận việc, báo cáo và nhận xét | UC05 đọc mã nhiệm vụ, người nhận, hạn và phiên bản. Hai người nhận cùng việc chỉ một người thành công. |
| uc05progress | Cập nhật, duyệt hoàn thành và lọc quá hạn | UC07 đọc tiến độ đã duyệt. Từ chối cập nhật từ phân công hết hiệu lực. |
| uc06review | Đợt đánh giá, tiêu chí, phiếu, tổng hợp và xác nhận | UC07 đọc kết quả đã xác nhận theo dự án và thành viên. Chặn tự chấm và nộp muộn. |
| uc07grades | Tổng kết, điều chỉnh, xuất, công bố, phúc khảo | Kiểm tra thiếu nguồn điểm, quyền xem điểm cá nhân và hạn phúc khảo. |

## Trước khi tách nhánh

1. Trưởng nhóm merge khung thư mục vào main và thống nhất một người giữ cấu hình Spring, pom.xml, lớp khởi động, core/shared và demo. Đề xuất thay đổi file chung qua PR riêng.
2. Mỗi chủ UC ghi hợp đồng vào file riêng `docs/guide/ucNN-api.md` trước khi triển khai. Ghi phương thức, đường dẫn, vai trò, trường bắt buộc, kiểu ID, trạng thái, lỗi và ví dụ dữ liệu. Bên sử dụng xác nhận rồi viết dữ liệu giả trong module của mình để làm song song. Phân biệt studentId với memberId.
3. Chốt một nơi định nghĩa mỗi entity. Theo [schema](../schema.md), chủ UC giữ các bảng trong mục của mình. Bên khác dùng giao diện công khai của module, không sửa repository hoặc sao chép entity. UC04 giữ tm_task và cung cấp thao tác đổi trạng thái theo version cho UC05. Nếu version cũ, hủy giao dịch và tải lại. UC06 giữ tm_final_review, UC07 chỉ đọc.

## Migration Flyway

Người được nhóm giao phụ trách schema nền tạo bản nền V1 cho cả 46 bảng theo schema đã gồm thay đổi V2 của dự án mẫu. Tạo bảng trước rồi bổ sung khóa ngoại để xử lý phụ thuộc hai chiều UC02 và UC03. Chỉ áp dụng cách đánh số này cho database mới.

Sau bản nền, mỗi vòng dùng một dải số. Vòng đầu UC01 dùng V101, UC02 dùng V102, tiếp tục đến UC07 dùng V107. Ví dụ tên file là `V105__uc05_progress_index.sql` trong `src/main/resources/db/migration/`. Vòng sau dùng V201–V207. Mỗi UC tối đa một file mỗi vòng. Chốt các file tham gia trước khi chạy trên database chung, áp dụng theo số tăng dần. Thay đổi đến muộn chuyển sang vòng kế tiếp. Không sửa migration đã áp dụng.

## Quy trình cho mỗi PR

1. Dùng đúng nhánh trong bảng phân công. D tách phần nối API UC07 khỏi PR giao diện.
2. Chỉ stage file thuộc phạm vi của PR. Kiểm tra `git diff --cached --name-only` trước khi commit. Tránh format toàn repo. Khi cần thay đổi API của UC khác, liên hệ chủ UC và ghi rõ PR phụ thuộc.
3. D đối chiếu giao diện với thiết kế bằng dữ liệu mẫu. Chủ UC chạy test backend và kiểm tra từ thao tác trên màn hình đến API thật, gồm cả trường hợp thành công và lỗi. Ghi rõ phần còn dùng dữ liệu mẫu. Gửi PR cho trưởng nhóm kèm kết quả kiểm thử và các thay đổi API hoặc migration.
4. Nếu có conflict, tác giả ghi rõ file liên quan và hành vi cần giữ trên PR, rồi báo trưởng nhóm. Thành viên không tự merge vào main hoặc tự giải quyết conflict. Trưởng nhóm đối chiếu hai nhánh với tác giả, xử lý conflict và chạy lại kiểm thử phần bị ảnh hưởng trước khi merge.
5. Trưởng nhóm kiểm tra các PR phụ thuộc và thứ tự migration trước khi merge. Khi tích hợp cả vòng, kiểm tra trên database trống và database của vòng trước. Chạy từ xác nhận hồ sơ, chốt nhóm và đề tài, giao việc, duyệt tiến độ, đánh giá chéo đến công bố và phúc khảo. Khi thiếu kết quả đã xác nhận, kiểm tra hệ thống không công bố điểm sai.
