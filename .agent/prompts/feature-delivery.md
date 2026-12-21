# Quy trình giao việc TravelMate từ backlog V2

Dùng một PBI cho mỗi lượt triển khai. Mở file tương ứng, sao chép khối prompt và điền thông tin trong dấu ngoặc vuông. Khi bắt đầu sprint, rà soát toàn bộ nhóm PBI của sprint bằng bước 00.

| Bước | Prompt | Kết quả để chuyển bước |
| --- | --- | --- |
| 00 | [Rà soát backlog và chọn PBI](00-backlog-triage.md) | Có thứ tự ưu tiên, phụ thuộc, ánh xạ issue và PBI đề xuất |
| 01 | [Phân tích PBI và lập kế hoạch](01-plan.md) | Kế hoạch và cách kiểm chứng từng AC được duyệt |
| 02 | [Triển khai và kiểm chứng](02-implement.md) | Có kết quả triển khai, kiểm thử và minh chứng |
| 03 | [Tự review độc lập](03-self-review.md) | Có kết luận đủ điều kiện đưa PR đi review |
| 04 | [Review PR và bàn giao](04-pr-review.md) | Có kết luận review và trạng thái DoD |

## Mốc kế hoạch trong workbook

| Phạm vi | PBI | Story points | Giờ dự kiến | Kết quả chính |
| --- | ---: | ---: | ---: | --- |
| Sprint 1 | 12 | 37 | 60 | Đăng nhập, phân quyền, danh mục, tạo chuyến, xếp hạng, kiểm tra lịch và chuẩn bị bộ ca |
| Sprint 2 | 10 | 36 | 59 | Baseline, sinh/sửa/chốt/mở lại lịch, nhập liệu bằng AI, chạy thử và đóng phiên bản MVP |
| Sprint 3 | 6 | 23 | 40 | CR-01, so sánh 20 cặp lịch, hồi quy, hiệu năng và bàn giao |
| Chưa xếp | 8 | 29 | — | Phần mở rộng sau MVP |

Kế hoạch ba tuần gồm 28 PBI, 96 SP và 159 giờ dự kiến. Workbook chưa có giờ khả dụng để đối chiếu năng lực. Trạng thái trong workbook là dữ liệu lập kế hoạch, cần kiểm chứng bằng GitHub, mã nguồn và minh chứng khi chọn việc.

## Áp dụng xuyên suốt

- Đọc [AGENTS.md](../../AGENTS.md), [playbook](../README.md), [quản trị](../governance.md), [kỹ năng issue](../skills/travelmate-issue-workflow/SKILL.md) và [quy trình GitHub](../../docs/issue-workflow.md). Chọn thêm tài liệu kiến trúc, stack và chất lượng theo phạm vi.
- Dùng workbook để xác định thứ tự, AC, quy tắc nghiệp vụ và phụ thuộc. Dùng issue đã xác minh để đối chiếu phạm vi giao việc, quyết định đã thống nhất và người phụ trách. Ghi rõ chênh lệch và xin quyết định cho phần bị ảnh hưởng.
- V2 chia quyền truy cập thành đăng nhập US-22, đăng xuất US-23, duy trì phiên US-24 và phân quyền US-04. Đăng ký US-21 thuộc phần chưa xếp sprint. US-12 cũ thành TECH-10. Xác minh ánh xạ trước khi dùng số issue hoặc nội dung ví dụ trong tài liệu cũ.
- Nhánh tính năng mới xuất phát từ origin/develop theo AGENTS.md, dù tài liệu Git cấp dưới còn nhắc origin/main. Flow PR là feature/* → develop → main. Quyền tạo/chuyển nhánh, stage, commit, push, mở PR, phân công, cập nhật board hoặc merge theo đúng hành động được giao.
