# TECH-06 · [#33](https://github.com/Duc-Debug/TravelMate/issues/33)

Tasks 90–93, Acceptance Criteria 80–82. Bản chạy thử sau mốc mvp-pre-cr-01. Mở [slide tiếng Anh](slides.html) bằng trình duyệt, dùng phím trái và phải, Home hoặc End. [Báo cáo](report.md) và [minh chứng kỹ thuật](../verification-sprint-3.md) đi cùng thư mục.

## Kịch bản diễn tập đề xuất

1. Người phụ trách cài đặt khởi động bản thử theo [README](../../README.md) trên SQLite riêng. Kiểm tra hai tài khoản khách thử nghiệm và một quản trị viên. Dùng hồ sơ trình duyệt riêng. Không trình chiếu mật khẩu.
2. Quản trị viên chọn Bảo tàng Điêu khắc Chăm tại Đà Nẵng. Đặt giờ thứ Ba, Tư, Năm từ 09 đến 17 giờ, chặng Ga Đà Nẵng tới bảo tàng 15 phút. Ban đầu không có ngày nghỉ riêng.
3. Người phụ trách planner đăng nhập khách A, tạo chuyến 01–02/06/2027, văn hóa 5, ngân sách 500.000 VND, 08–17 giờ mỗi ngày. Sinh lịch, đưa bảo tàng sang 02/06 lúc 10 giờ. Lưu, chốt, mở lại. Khách B không thấy chuyến của A.
4. Quản trị viên thêm ngày nghỉ riêng 02/06/2027. A mở lại, chỉ ra cảnh báo ở lượt bảo tàng. Sinh bản xem trước và kiểm tra ngày 02/06 không có lượt đó. Bỏ ngoại lệ rồi mở lại để xác nhận hết cảnh báo.
5. Người phụ trách đánh giá mở [SC-01 và SC-20](../evidence/comparison.md), giải thích chi phí di chuyển tăng và trường hợp trống. Trình bày 20 lần đo độc lập và test âm 18/20.
6. Người điều phối đối chiếu [SRS](../srs.md), [UML](../uml.md), bằng chứng Git, khai báo AI, phiên bản và cách cài đặt. Ghi ngày, người trình bày, SHA, lỗi demo và kết quả diễn tập thực tế trước khi nộp.

## Truy vết đóng góp

Đối chiếu bằng `git shortlog -sn e715c08` và `git show --stat <SHA>`. Các tên dưới đây là danh tính Git, có thể là bí danh của cùng người. Cần nhóm xác nhận ánh xạ với danh sách thành viên và người trình bày.

| Tên Git | SHA mẫu | Việc quan sát được |
| --- | --- | --- |
| ngvantun205 | dfee1b7 | Kiểm tra cặp TECH-09, PR #64 |
| DucGiap | 1943d9b | Lưu thay đổi yêu cầu và kiểm tra lại lịch, PR #60 |
| Viet nguyen | c300c8b | Test AI, PR #63 |
| Tên của bạn | 9d0dee1 | Test danh sách chuyến và quyền US-18, PR #58. Chưa rõ tác giả |
| Duc-Debug | d455746 | Merge PR #59 |
| nguyenviet1705 | 1ba01b0 | Merge PR #58 |
| tranthuyduyen | e715c08 | Merge PR #63 |

Đợt TECH-03/04/05/06 có sử dụng OpenAI Codex để hỗ trợ phân tích, viết mã, kiểm thử và soạn tài liệu. Chưa xác nhận việc dùng trợ lý AI của từng thành viên trong các đợt trước. Không quy thay đổi chưa commit cho cá nhân.

## Kiểm tra trước khi nộp

- [x] Có báo cáo và slide tiếng Anh, số liệu thử nghiệm và hồ sơ CR.
- [x] Có tài liệu use case, lớp, tuần tự và thành phần của bản tích hợp.
- [ ] Chạy TECH-10 từ checkout sạch, kiểm tra bản demo không dùng API bản đồ.
- [ ] Kiểm tra UI tại 320, 375, 768, 1024, 1440 px, Tab, Shift+Tab, Enter, focus, lỗi và thử lại.
- [ ] Gắn PR review, log sau review và SHA phát hành. Đối chiếu lại SRS/UML và chạy lại số liệu nếu mã thay đổi.
- [ ] Xác nhận thành viên, khai báo AI, phân công và lưu bằng chứng demo trực tiếp hoặc video thuyết minh.
