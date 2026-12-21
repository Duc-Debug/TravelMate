# Quy trình giao việc TravelMate từ backlog V2

Dùng một PBI cho mỗi lượt triển khai. Mở file tương ứng, sao chép khối prompt và điền thông tin trong dấu ngoặc vuông. Khi bắt đầu sprint, rà soát toàn bộ nhóm PBI của sprint bằng bước 00.

| Bước | Prompt | Kết quả để chuyển bước |
| --- | --- | --- |
| 00 | [Rà soát backlog và chọn PBI](00-backlog-triage.md) | Có thứ tự ưu tiên, phụ thuộc, ánh xạ issue và PBI đề xuất |
| 01 | [Phân tích PBI và lập kế hoạch](01-plan.md) | Kế hoạch và cách kiểm chứng từng AC được duyệt |
| 02 | [Triển khai và kiểm chứng](02-implement.md) | Có kết quả triển khai, kiểm thử và minh chứng |
| 03 | [Tự review độc lập](03-self-review.md) | Có kết luận đủ điều kiện đưa PR đi review |
| 04 | [Review PR và bàn giao](04-pr-review.md) | Có kết luận review và trạng thái DoD |

## Mốc kế hoạch trong `TravelMate_Scrum_Backlog_V2.xlsx`

| Phạm vi | PBI | Story points | Giờ dự kiến | Kết quả chính |
| --- | ---: | ---: | ---: | --- |
| Sprint 1 | 12 | 37 | 60 | Đăng nhập, phân quyền, danh mục, tạo chuyến, xếp hạng, kiểm tra lịch và chuẩn bị bộ ca |
| Sprint 2 | 10 | 36 | 59 | Baseline, sinh/sửa/chốt/mở lại lịch, nhập liệu bằng AI, chạy thử và đóng phiên bản MVP |
| Sprint 3 | 6 | 23 | 40 | CR-01, so sánh 20 cặp lịch, hồi quy, hiệu năng và bàn giao |
| Chưa xếp | 8 | 29 | — | Phần mở rộng sau MVP |

Kế hoạch ba tuần gồm 28 PBI, 96 SP và 159 giờ dự kiến. Trạng thái trong workbook là dữ liệu lập kế hoạch, cần kiểm chứng bằng GitHub, mã nguồn và minh chứng khi chọn việc.

## Trạng thái nền tảng & kiến trúc hiện tại

- **Nền tảng đã dựng:** `TECH-01` (khởi tạo dự án & SQLite), `US-22` (đăng nhập), `US-23` (đăng xuất), `US-24` (duy trì phiên) đã có mã nguồn và test cơ bản; kiến trúc Backend đã chuẩn hóa theo **Hexagonal + DDD** (`domain/{model,validation,exception,policy}`, `application/{port,service,exception}`, `adapter/{in/web/{controller,validation,exception},out/{sqlite,memory,security},config}`) và Frontend theo **Feature-based** (`app/`, `features/`, `shared/`, `styles/`).
- **Nhóm PBI kế tiếp trong Sprint 1:** `US-04` (Phân quyền và bảo vệ chuyến đi) $\rightarrow$ `US-01` (Quản lý điểm tham quan) $\rightarrow$ `US-02` (Khai báo giờ và chặng) $\rightarrow$ `US-03` (Tạo chuyến và nhập yêu cầu) $\rightarrow$ `US-05` $\rightarrow$ `US-06` $\rightarrow$ `TECH-08`.

## Áp dụng xuyên suốt

- Đọc [AGENTS.md](../../AGENTS.md), [playbook](../README.md), [quản trị](../governance.md), [vai trò](../roles.md), [kỹ năng issue](../skills/travelmate-issue-workflow/SKILL.md) và [quy trình GitHub](../../docs/issue-workflow.md). Chọn thêm tài liệu kiến trúc (`hexagonal.md`, `solid.md`), stack (`java-spring-maven.md`, `react-vite-javascript.md`) và chất lượng (`testing.md`, `api-contracts.md`, `security-and-secrets.md`) theo phạm vi.
- Dùng `TravelMate_Scrum_Backlog_V2.xlsx` để xác định thứ tự, AC, quy tắc nghiệp vụ (BR) và phụ thuộc. Dùng issue đã xác minh trên `Duc-Debug/TravelMate` để đối chiếu phạm vi giao việc, quyết định đã thống nhất và người phụ trách.
- V2 chia quyền truy cập thành đăng nhập `US-22`, đăng xuất `US-23`, duy trì phiên `US-24` và phân quyền `US-04`. Đăng ký `US-21` thuộc phần chưa xếp sprint. `US-12` cũ thành `TECH-10`. Xác minh ánh xạ trước khi dùng số issue.
- Nhánh tính năng mới xuất phát từ `origin/develop` theo `AGENTS.md`. Flow PR là `feature/* -> develop -> main`. Mọi hành động tạo/chuyển nhánh, stage, commit, push, mở PR, phân công hoặc merge đều phải tuân theo [quản trị](../governance.md).
