# 01. Phân tích PBI và lập kế hoạch

```text
Lập kế hoạch cho PBI [US-NN hoặc TECH-NN], GitHub issue [số/URL hoặc cần xác minh]. Mục tiêu giao việc [mục tiêu]. Áp dụng .agent/prompts/feature-delivery.md.

1. Kiểm tra nhánh hiện tại, git status --short --branch, git diff và git diff --cached. Xác định thay đổi sẵn có và phần trùng phạm vi.
2. Lấy dòng PBI từ workbook V2, đọc các việc con, BR, AC, vai trò, dữ liệu mẫu và phụ thuộc liên quan. Xác minh issue thuộc Duc-Debug/TravelMate, đọc tiêu đề, trạng thái, mô tả, AC, bình luận, assignee, việc liên kết và phụ thuộc. Ghi lại khác biệt và dừng lập kế hoạch chi tiết cho phần chưa thống nhất.
3. Kiểm tra mã nguồn, test, README và luồng thực tế. Lập bảng Mã AC | BR/việc con | bằng chứng hiện tại | đã có/còn thiếu/cần xác minh | cách kiểm chứng. Bao gồm luồng chính, biên, lỗi và quyền khi áp dụng.
4. Đề xuất phạm vi, các file dự kiến, thay đổi theo lớp domain/application/adapter và frontend, ảnh hưởng API/dữ liệu/bảo mật/cấu hình/tương thích, thứ tự triển khai và lệnh hoặc dữ liệu kiểm thử. Nêu rõ quyết định nào cần phê duyệt theo governance. Đề xuất tên nhánh và commit, dùng mã PBI đã xác minh. Nếu TECH chưa có quy ước tên nhánh được xác nhận, nêu đề xuất để team duyệt.
5. Trả về brief PBI, ánh xạ issue, bảng AC, phạm vi, thiết kế, thứ tự làm, kế hoạch kiểm chứng và điều kiện sẵn sàng còn thiếu. Giữ bước này ở chế độ chỉ đọc và chờ duyệt kế hoạch trước bước 02.
```
