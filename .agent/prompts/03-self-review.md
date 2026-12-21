# 03. Tự review độc lập

```text
Review ở chế độ chỉ đọc phần triển khai [mã PBI] / [GitHub issue] theo .agent/prompts/feature-delivery.md. Đọc backlog V2, các AC/BR, kế hoạch được duyệt, diff và bằng chứng kiểm thử.

1. Đối chiếu từng AC và việc con với hành vi thực tế, gồm ca chính, lỗi, biên và quyền nếu liên quan. Kiểm tra phần chưa có minh chứng và các khả năng hồi quy.
2. Kiểm tra trách nhiệm từng lớp Hexagonal, SOLID, hợp đồng API, xác thực/phân quyền, dữ liệu, bảo mật và cấu hình. Kiểm tra loading, rỗng, lỗi và khả năng tiếp cận nếu có UI.
3. Kiểm tra diff ngoài phạm vi, file sinh tự động, secrets, comment trái quy ước repo, chất lượng test và mức tái lập của minh chứng.
4. Trả về bảng Mức độ | File/dòng | AC/BR | Phát hiện | Tác động | Cách sửa. Kết luận một trong ba trạng thái: Sẵn sàng review PR, Cần sửa, Cần làm rõ. Ghi rõ kiểm tra nào đã đối chiếu hoặc chưa thể chạy. Khi cần sửa, đưa phát hiện về bước 02.
```
