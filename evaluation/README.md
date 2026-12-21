# TravelMate — Bộ dữ liệu đánh giá

TECH-08 chuẩn bị dữ liệu mô phỏng phiên bản 1 cho `SC-01` đến `SC-20` trong [backlog V2](../TravelMate_Scrum_Backlog_V2.xlsx). Hai thuật toán dùng cùng bộ JSON. Công cụ chạy bằng Node.js của dự án.

```powershell
$fixtures = Join-Path $env:TEMP 'travelmate-fixtures-v1'
node evaluation/fixtures.mjs generate $fixtures
node evaluation/fixtures.mjs validate $fixtures
node --test evaluation/fixtures.test.mjs
```

Hai lần sinh tạo cùng nội dung cho 20 tệp JSON. Trình chạy đánh giá có thể import `loadFixtures(directory)` để tải toàn bộ đầu vào trước khi gọi hai thuật toán. Nếu thiếu tệp, hàm báo mã ca và dừng trước khi trả về dữ liệu. CLI `validate` cũng trả mã thoát 1 trong trường hợp đó.

| Trường JSON | Quy ước |
| --- | --- |
| `fixtureVersion`, `scenarioId` | Phiên bản số nguyên và mã ca. |
| `trip` | Điểm xuất phát `origin`, ngân sách toàn chuyến bằng VND, trọng số theo nhóm và khung giờ từng ngày. Giờ dùng định dạng địa phương `HH:mm`. |
| `attractions` | Mã điểm, nhóm, trạng thái, phí VND, số phút tham quan và các khung mở cửa theo ngày. Mảng khung rỗng nghĩa là điểm đóng cửa. |
| `travelLegs` | Danh sách chặng có hướng với `from`, `to` và `minutes`. Chặng vắng mặt là thiếu dữ liệu. Giá trị 0 là chặng hợp lệ. |

Các nhóm `culture`, `beach`, `nature`, `food` lần lượt tương ứng với V, B, T, M trong bảng kịch bản. Điểm xuất phát ký hiệu O trong mô tả được lưu là `origin`, để phân biệt với điểm tham quan có mã `O`. Bộ ca độc lập với dữ liệu SQLite và API.
