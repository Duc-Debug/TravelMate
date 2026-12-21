# 04. Review PR và bàn giao

```text
Review PR [số/URL] cho [mã PBI] / [GitHub issue] theo .agent/prompts/feature-delivery.md. Áp dụng chế độ chỉ đọc cho review. Thực hiện hành động ghi trên GitHub riêng khi đã được giao đúng hành động.

1. Xác nhận PR và issue trong Duc-Debug/TravelMate. Đọc mô tả, diff, check CI, review hiện có, backlog V2, các AC/BR, phụ thuộc và minh chứng bước 02–03.
2. Kiểm tra nhánh đích develop cho PR tính năng, hoặc nguồn develop cho PR vào main. Kiểm tra Branch Flow, Backend và Frontend. Đối chiếu từng AC với diff và kết quả kiểm thử, gồm quyền, lỗi, hồi quy và các hồ sơ bàn giao theo backlog.
3. Với mô tả PR cần soạn theo yêu cầu, ghi thay đổi, cách kiểm chứng và số issue thực tế. Dùng Closes #N khi PR hoàn thành toàn bộ AC, hoặc Related to #N khi làm một phần. GitHub tự đóng qua từ khóa khi PR vào nhánh mặc định. Áp dụng quy trình nhóm nếu cập nhật issue ở mốc merge develop.
4. Trả về bảng Mức độ | File/dòng | AC | Phát hiện | Tác động | Cách sửa và kết luận Approve, Request changes hoặc Needs clarification. Nêu PBI, link issue/PR, nhánh, commit, kiểm tra đã chạy hoặc bị chặn và AC còn mở.
5. Đối chiếu DoD trước khi báo Hoàn tất: đủ AC, việc con, minh chứng, tích hợp, review/merge theo flow, test và hồi quy đạt, tài liệu khớp bản chạy và team xác nhận. Ghi đề xuất cập nhật issue, board hoặc workbook khi cần. Chỉ cập nhật các nguồn này trong phạm vi được giao.
```
