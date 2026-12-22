# Kiểm chứng Sprint 3 ngày 22/12/2026

Bản nền `e715c080710f4d2f5094b77b59502316fd6d6f67`, tag local `mvp-pre-cr-01`. Bản sau bảo trì là working tree của nhánh `feature/tech-03-04-05-06-sprint-3`, chưa có commit phát hành. Không dùng SQLite của người dùng trong các lần chạy.

## TECH-05 · [#29](https://github.com/Duc-Debug/TravelMate/issues/29)

Product Backlog 28, Tasks 73–76, Business Rules 7 và 29, Acceptance Criteria 69–70. CR-01 yêu cầu đóng một điểm riêng theo ngày mà không sửa giờ tuần hay xóa lịch đã lưu.

- T1. Dữ liệu lịch là bản chụp. Chỉ thay giờ tuần khi tạo chuyến sẽ bỏ sót lịch cũ. Quy tắc `Place.withClosures` áp dụng trên bản đọc khi mở, kiểm tra, lưu, xác nhận và kiểm tra lại yêu cầu. Bản chụp gốc và revision không đổi khi admin cập nhật ngày nghỉ. Khi khách đang mở trang, cần mở lại để nhận khung giờ mới. API sinh lịch dùng fixture do bên gọi gửi. Công cụ đánh giá không tự đọc danh mục SQLite.
- T2. Trước thay đổi, [test đỏ](evidence/tests.txt) gọi PUT ngày nghỉ, nhận 404 thay vì 401. Test vòng đời ban đầu tạo thêm một chuyến trong DB dùng chung khiến test cũ thấy 3 thay vì 2 chuyến. Đã tách TripLifecycleIntegrationTest sang SQLite tạm riêng, giữ nguyên kiểm tra cũ.
- T3. Bảng mới có khóa (attraction_id, closure_date). PUT cần header ghi, phiên quản trị và điểm hoạt động. Test ghi nhận 401, 403, 400 khi thiếu trường, 404 với điểm không tồn tại, ghi lặp chỉ có một ngày. Lịch xác nhận giữ nguyên plan, revision. POST check trả đúng một OPENING_HOURS cho museum ngày 02/06/2027. Sinh lại riêng ngày này không có lượt. Bỏ ngoại lệ thì hết cảnh báo.
- T4. [Kết quả theo ngày](evidence/closures.json) dùng cùng fixture giờ hiệu lực và checker cho BL/TM. Ngày 01 và 03/06/2027 có A. Ngày 02/06 có A khi mở và trống khi đóng. Đây là phép thử thuật toán độc lập với kiểm thử HTTP/SQLite bên trên.

## US-11 · [#11](https://github.com/Duc-Debug/TravelMate/issues/11)

[Trước](evidence/before.json) và [sau](evidence/after.json) cùng SHA-256 `B405E7E128278D4B28E6B4F3339A623082A56A7737D1B43A7DF880DD1D229356`. [Bảng từng cặp và lịch mẫu](evidence/comparison.md) khớp SC-01 đến SC-20, Acceptance Criteria 102–121. Mỗi cặp dùng fixture v1, thứ hạng chung và POST /api/itineraries/check. Giữ nguyên bộ ca chuẩn, tách riêng bốn phép thử ngày để phát hiện tác động CR. Không điền workbook.

## TECH-03 · [#30](https://github.com/Duc-Debug/TravelMate/issues/30)

Tasks 81–84, AC 74–75. Java 21.0.11, Maven 3.9.16, Node 24.19.0. [Backend](evidence/tests.txt) qua 99/99 ở cả mvn test và mvn verify. [Frontend](evidence/frontend-tests.txt) qua 38/38, npm run build thành công. [Đánh giá](evidence/evaluation-tests.txt) qua 21/21.

| Bước | Quan sát qua test HTTP thật với SQLite tạm | Kết quả |
| --- | --- | --- |
| Đăng nhập và chuẩn bị | Phiên admin và khách riêng, ga Đà Nẵng đến museum 15 phút | Đạt |
| Tạo | 01–02/06/2027, 500.000 VND, văn hóa 5, trả 201 và liên kết itineraryId | Đạt |
| Sinh | Dùng dữ liệu lịch từ GET, POST generate trả 200, ngày đầu có museum | Đạt |
| Sửa và lưu | Chuyển museum qua ngày hai lúc 10 giờ, không vi phạm | Đạt |
| Chốt và mở lại | CONFIRMED, khớp toàn bộ plan, admin đọc lịch riêng nhận 404 | Đạt |
| Hồi quy | Lỗi giờ mở gắn đúng lượt. Test cũ kiểm tra revision cũ trả 409 và quyền chủ chuyến | Đạt |
| AI đủ | Huế, ngày 02/06, ga Huế, 08–17h, 800.000 VND, văn hóa 5. Không có trường lỗi, không tự lưu | Đạt |
| AI thiếu | Thiếu ngày kết thúc, thiếu trọng số. Để trống và yêu cầu xác nhận | Đạt |
| AI mơ hồ | Đi Đà Nẵng hôm nào rảnh. Không tự điền ngày hoặc ngân sách | Đạt |
| AI lỗi | Timeout 504, sai cấu trúc 502. Không thay đổi danh sách chuyến | Đạt |

Ca AI dùng FakeAi của TripPrefillApiTest. BR-22 được kiểm tra trong ItineraryViolationPolicyTest và bộ test compare. [PR #63](https://github.com/Duc-Debug/TravelMate/pull/63), [#58](https://github.com/Duc-Debug/TravelMate/pull/58), [#62](https://github.com/Duc-Debug/TravelMate/pull/62) là đầu vào. PR #65 chưa merge. Còn thiếu PR của đợt này, review độc lập và log chạy lại sau review cho AC2.

## TECH-04 · [#31](https://github.com/Duc-Debug/TravelMate/issues/31)

Tasks 85–86, AC 76–77. [Cấu hình và 20 lần đo](evidence/performance.json) trên Windows 11, Ryzen 5 7535HS, RAM 7.863.046.144 byte. Backend cùng máy, cổng 18093. Fixture PERF-01 có 100 điểm, 7 ngày, ngân sách 3 triệu, thứ tự ID cố định. Đồng hồ bao gồm gửi JSON, nhận, đọc, chuẩn hóa kết quả. Không tính chuẩn bị fixture, xếp hạng hay render. Ba lần làm nóng tách riêng. Chạy tuần tự 20 lần, mỗi lần có 49 lượt. 20/20 đạt, nhỏ nhất 266,18 ms, trung bình 284,41 ms, lớn nhất 321,90 ms. Đây là phép đo local, chưa đánh giá tải đồng thời. Test ngưỡng xác nhận 19 lần đúng 3.000 ms đạt, 18/20 không đạt và không nhận mẫu thiếu.

## Chạy lại

Dùng SQLite tạm trên mỗi bản, khởi động backend theo README. Chạy `mvn test` và `mvn verify` từ backend, `npm run build` từ frontend. Từ thư mục gốc trong PowerShell, thay cổng bằng cổng backend đang chạy.

```powershell
node --test (Get-ChildItem frontend/src -Recurse -Filter '*.test.js').FullName
node --test evaluation/*.test.mjs
$url = 'http://localhost:18093'
$out = Join-Path $env:TEMP ([guid]::NewGuid())
$f = Join-Path $out 'fixtures'
node evaluation/fixtures.mjs generate $f
node evaluation/fixtures.mjs validate $f
node evaluation/run-comparison.mjs --base-url $url --fixtures $f --out-dir $out
node evaluation/closure-regression.mjs $url
node evaluation/performance.mjs $url
```
