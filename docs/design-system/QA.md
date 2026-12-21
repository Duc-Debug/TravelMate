# Kiểm tra trước khi ghép nhánh

Ghi rõ issue, US, AC, trình duyệt, kích thước, thao tác, kết quả mong đợi, thực tế và minh chứng. Không đánh dấu đạt nếu chưa chạy.

| Thử | Kết quả cần đạt |
|---|---|
| Mở /ocean.html tại 320, 375, 768, 1024 và 1440px | Không cuộn ngang, chữ không mất dấu, thanh không che nội dung |
| Chuyển Liquid, CSS, Nền đặc | Hình thức thay đổi, lựa chọn hiện tại còn nguyên |
| Tab, Shift+Tab, Enter, click | Focus rõ, mỗi lần chỉ đổi một mục, không bị lớp kính chặn |
| Liquid trên Chromium | Trong DevTools so sánh getBoundingClientRect() của nav và .glass, sai số dưới 1px sau khi ổn định. Kiểm tra filter và nền sọc |
| Safari iOS và Firefox | Không yêu cầu khúc xạ. Nội dung và thao tác vẫn đầy đủ, chọn CSS nếu chất lượng thấp |
| Reduced motion và forced colors | Không chạy khúc xạ khi giảm chuyển động, nền đặc khi buộc màu |
| Sau khi tích hợp | Không lỗi console, ảnh sáng và tối đều đọc được. Test zoom 200%, mạng chậm, lỗi API, rỗng, retry và phiên hết hạn |
| Planner | Kiểm tra phí bằng hạn mức, vượt hạn mức, chặng đảo chiều, trùng điểm, giờ đóng cửa, lịch trống, hủy thay lịch |
| Phân quyền | Khách khác không đọc được chuyến, khách thường không ghi danh mục. Kiểm tra cả API |
| Bàn giao | npm run build, test liên quan, ghi rõ kiểm tra chưa chạy |

## Mẫu PR
- Issue / US / AC / BR
- Thay đổi giao diện và thành phần dùng lại
- Lệnh đã chạy và kết quả
- Ảnh desktop và mobile, chế độ dự phòng
- Giới hạn và việc còn lại
