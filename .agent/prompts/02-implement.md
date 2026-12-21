# 02. Triển khai và kiểm chứng

```text
Triển khai [mã PBI] / [GitHub issue] theo [kế hoạch đã duyệt], [quyết định bổ sung], [các hành động Git được phép]. Áp dụng .agent/prompts/feature-delivery.md.

1. Đọc lại AC/BR, phụ thuộc và hướng dẫn áp dụng. Kiểm tra nhánh, working tree và phần staged. Khi được giao tạo nhánh tính năng, dùng lại nhánh phù hợp nếu có hoặc tạo từ origin/develop sau khi kiểm tra an toàn.
2. Bám theo các việc con đã duyệt. Giữ adapter → application → domain trong vn.travelmate và quy ước React/Vite hiện tại. Tái sử dụng logic hiện có. Tuân thủ quy tắc về comment của repo. Giữ thay đổi của người khác và xin quyết định nếu phát sinh thay đổi ngoài phạm vi duyệt hoặc thuộc nhóm cần phép theo governance.
3. Kiểm chứng từng AC bằng dữ liệu workbook và luồng ứng dụng thực tế. Chạy mvn test trong backend và npm run build trong frontend theo phần bị ảnh hưởng, cùng các kiểm tra theo README/kế hoạch. Ghi kết quả thực tế, minh chứng và AC còn mở.
4. Khi PBI yêu cầu đánh giá thuật toán, dùng đầu vào và bộ kiểm tra chung cho BL/TM. Với US-11, chạy SC-01 đến SC-20 trong Acceptance Criteria và lưu từng cặp lịch, số vi phạm, độ bao phủ, số lượt, phút đi và trường hợp lịch trống. Với TECH-05/CR-01, kiểm tra thẻ MVP trước bảo trì, lưu phân tích tác động, test đỏ/xanh, hồi quy ngày thường/ngoại lệ và chạy lại bộ ca theo V2. Với TECH-04, lưu cấu hình và 20 lần đo, kiểm tra ngưỡng ít nhất 19/20 lần ≤ 3 giây.
5. Tự đọc diff và chạy git diff --check. Khi được phép stage hoặc commit, chỉ đưa phần thuộc PBI vào stage và kiểm tra staged diff trước khi commit. Báo nhánh, hash nếu có, file thay đổi, bảng AC | kết quả | minh chứng, lệnh kiểm thử, việc con còn thiếu và trạng thái DoD. Chuyển kết quả sang bước 03.
```
