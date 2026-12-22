# Giao diện TeamMatch

Theo TeamMatch-Frontend, dự kiến dùng React, TypeScript và Vite. Thanh trên cùng chọn học phần và nhóm dự án. Thanh bên mở các màn hình theo vai trò. Vùng chính hiển thị danh sách và chi tiết đang chọn. Trên điện thoại, mở chi tiết ở trang riêng.

Dùng chung src/shared cho điều hướng, thông báo, trạng thái đang tải, danh sách trống và lỗi truy cập. Khi lưu lỗi, giữ dữ liệu đang nhập và cho phép thử lại.

## [UC01 · Hồ sơ sinh viên và năng lực](src/features/uc01profile)

Sinh viên xem điểm và năng lực, sửa hồ sơ và đính kèm minh chứng. Người phụ trách mở danh sách chờ để xác nhận hoặc yêu cầu bổ sung.

## [UC02 · Đăng ký và thành lập nhóm](src/features/uc02formation)

Sinh viên chọn vai trò và nguyện vọng. Người phụ trách xem phương án theo nhóm, điều chỉnh thành viên rồi chốt. Khóa chỉnh sửa khi hết hạn đăng ký.

## [UC03 · Đăng ký đề tài và tạo dự án](src/features/uc03topic)

Đại diện nhóm xếp tối đa ba nguyện vọng hoặc gửi đề xuất mới. Giảng viên phản hồi và chốt đề tài. Hiển thị dự án sau khi chốt.

## [UC04 · Kế hoạch, phân công và báo cáo nhiệm vụ](src/features/uc04work)

Trưởng nhóm lập kế hoạch và phân công trên bảng nhiệm vụ. Thành viên mở chi tiết để nhận việc, nộp báo cáo và xem nhận xét.

## [UC05 · Theo dõi và duyệt tiến độ](src/features/uc05progress)

Thành viên cập nhật phần trăm và ghi chú trên nhiệm vụ của UC04. Trưởng nhóm duyệt hoàn thành. Giảng viên lọc các việc quá hạn.

## [UC06 · Đánh giá chéo thành viên](src/features/uc06review)

Giảng viên đặt thời hạn và tiêu chí. Sinh viên chọn đồng đội, chấm theo tiêu chí và gửi trước hạn. Loại chính mình khỏi danh sách. Giảng viên xác nhận bảng tổng hợp.

## [UC07 · Tổng kết, công bố điểm và phúc khảo](src/features/uc07grades)

Giảng viên xem điểm thành phần, điều chỉnh, xuất và công bố bảng điểm. Sinh viên chỉ xem kết quả được cấp quyền và gửi phúc khảo trong hạn.
