# TECH-09 — Chạy thử trước CR-01

[Issue #28](https://github.com/Duc-Debug/TravelMate/issues/28) · Sprint 2 · 22/12/2026

Lần chạy dùng nền `586b7a95f0d444dd9336137a53bbe6e2744102fc` và thay đổi TECH-09 chưa commit. SHA này chưa đại diện cho MVP. Node 24.19.0, Java 21.0.11, Maven 3.9.16. Backend Spring Boot chạy cổng 18091 với SQLite tạm. Dùng [quy trình chạy thử](../evaluation/README.md) và thay cổng 8080 bằng 18091.

## T1 · TECH-09-AC1

Đối chiếu Acceptance Criteria dòng 102–121. Hai lần chạy SC-01 đến SC-20 với fixture v1, cùng thứ hạng và cùng API kiểm tra cho 40 đầu ra mỗi lần. Hai tệp JSON giống nhau, SHA-256 `B405E7E128278D4B28E6B4F3339A623082A56A7737D1B43A7DF880DD1D229356`.

| Chỉ số | BL | TM |
| --- | ---: | ---: |
| Vi phạm | 0 | 0 |
| Bao phủ trung bình | 62,5% | 70,8% |
| Lượt | 90 | 98 |
| Phút đi | 1.350 | 1.455 |
| Lịch khả thi | 19 | 19 |
| Lịch trống | 1 | 1 |

SC-01 cho BL [A] và TM [B, A]. SC-20 cho hai lịch trống, độ bao phủ 0%, không khả thi. Không dùng AI hoặc chuyến riêng của khách.

## T2 · TECH-09-AC2

Trên bản sao kết quả thật, đổi riêng `tm.fixtureVersion` của SC-07 thành 2 và gọi lại `compareScenarioPairs` với bộ ca v1. Báo cáo ghi `FIXTURE_VERSION_MISMATCH`, `complete=false`, 19 cặp. Tổng lượt BL giảm từ 90 xuống 87, TM từ 98 xuống 91. Bản gốc giữ nguyên. Test tự động kiểm tra thêm trường hợp thiếu một phía, sai mã, thiếu phiên bản và cả hai phía cùng sai.

Hai test hồi quy thất bại trước khi sửa. Sau khi sửa, `node --test evaluation/*.test.mjs` đạt 20/20, `mvn test` trong backend đạt 84/84 và `npm run build` trong frontend thành công.

## Điều kiện chốt MVP

US-13 và US-18 còn mở tại thời điểm chạy. Sau khi tích hợp các phụ thuộc và review, chạy lại trên commit sạch được chọn, lưu báo cáo kèm SHA và xác nhận tag trước CR-01. Chưa tạo tag. Giữ riêng báo cáo sau bảo trì của US-11.
