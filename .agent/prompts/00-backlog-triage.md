# 00. Rà soát backlog và chọn PBI

```text
Rà soát TravelMate_Scrum_Backlog_V2.xlsx cho [Sprint hoặc danh sách mã PBI]. Áp dụng hướng dẫn chung trong .agent/prompts/feature-delivery.md. Thực hiện ở chế độ chỉ đọc.

1. Đọc Product Overview để lấy mục tiêu sprint, năng lực và DoD. Đọc User Roles và Epics để hiểu quyền, mục tiêu demo và phạm vi.
2. Từ Product Backlog, lấy mã PBI, thứ tự, ưu tiên, sprint, SP, trạng thái, điều kiện đầu, BR, phụ thuộc và đầu mối. Nối theo mã PBI với Tasks để lấy việc con, giờ, trạng thái và minh chứng, rồi nối với Acceptance Criteria theo mã AC và Business Rules theo mã BR. Ghi tên sheet và dòng khi báo phát hiện.
3. So phạm vi và trạng thái với issue/PR và mã nguồn hiện hành. Kiểm tra các phụ thuộc đã có minh chứng. Tìm issue tương ứng trong Duc-Debug/TravelMate bằng mã và nội dung, xác nhận số GitHub riêng. Đánh dấu nếu thiếu issue, có nhiều kết quả, hoặc issue dùng phạm vi backlog cũ. Báo giới hạn nếu không đọc được GitHub.
4. Xếp PBI bắt buộc theo thứ tự backlog và mức sẵn sàng của phụ thuộc. Đối chiếu giờ dự kiến với giờ khả dụng khi có. Giữ phần chưa xếp ngoài phạm vi sprint trừ khi team đã chốt thay đổi. Với nhóm đánh giá, kiểm tra thứ tự TECH-08 → TECH-09 → TECH-05/CR-01 → US-11 và các phụ thuộc khác ghi trong workbook.
5. Trả về mục tiêu sprint, bảng PBI | GitHub issue | SP/giờ | phụ thuộc | tình trạng có bằng chứng | việc tiếp theo, các điểm thiếu cần xác nhận, và một PBI đề xuất để chuyển sang bước 01.
```
