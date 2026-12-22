# TravelMate — Bộ dữ liệu đánh giá

## TECH-09 — Chạy thử trước CR-01

Khởi động backend theo README gốc với SQLite thử nghiệm riêng. Từ thư mục gốc, dùng một thư mục mới cho mỗi lần chạy.

```powershell
$out = Join-Path $env:TEMP ("tech-09-" + [guid]::NewGuid())
$fixtures = Join-Path $out 'fixtures'
node evaluation/fixtures.mjs generate $fixtures
node evaluation/fixtures.mjs validate $fixtures
node --test evaluation/*.test.mjs
node evaluation/run-comparison.mjs --base-url http://localhost:8080 --fixtures $fixtures --out-dir $out
```

Kiểm tra mã thoát và đọc `comparison-report.json` cùng `comparison-report.md`. Mỗi ca dùng cùng dữ liệu, thứ hạng và API kiểm tra. JSON lưu hai lịch, phiên bản, lỗi và chỉ số theo từng ca. Chỉ chấp nhận 20/20 cặp với 40 đầu ra. Lịch trống vẫn là đầu ra và không khả thi.

CLI trả mã khác 0 khi có lỗi hoặc báo cáo chưa đủ cặp. Xem `missingScenarios` khi thiếu kết quả và `invalidPairs` khi sai mã hoặc phiên bản. Cả hai phía của cặp lỗi đều bị loại khỏi tổng hợp. Kết quả cũ thiếu phiên bản cần chạy lại. Lưu riêng bộ ca và báo cáo kèm SHA đã kiểm chứng trước khi bảo trì. Xem [hồ sơ TECH-09](../docs/tech-09-verification.md).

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

## Baseline nối cuối ngày

TECH-02 dùng `await buildBaseline(fixture, rankedAttractionIds, isFeasible)` trong [baseline.mjs](baseline.mjs). Hàm duyệt điểm theo thứ hạng và thử nối vào cuối từng ngày, từ ngày đầu đến ngày cuối. Mỗi lần thử gửi lịch của **toàn chuyến** qua `isFeasible(fixture, proposedPlan)` để bộ kiểm tra có đủ dữ liệu đánh giá ngân sách chung. Điểm được thêm vào ngày hợp lệ đầu tiên. Nếu mọi ngày đều từ chối, giữ nguyên lịch đã chấp nhận.

Kết quả là một danh sách theo ngày gồm `date` và `attractionIds` theo thứ tự tham quan. Bộ kiểm tra nên xử lý lịch đề xuất như dữ liệu chỉ đọc. Thời gian bắt đầu, thời gian di chuyển và lỗi theo loại do bộ kiểm tra lập lịch tính từ bộ ca và thứ tự điểm.

```mermaid
sequenceDiagram
    participant Runner as Evaluation runner
    participant Ranker as Shared ranking
    participant Planner as Selected planning strategy
    participant Checker as Shared constraint checker
    Runner->>Ranker: Rank attractions for the fixture
    Ranker-->>Runner: Ranked attraction IDs
    Runner->>Planner: Fixture, ranked IDs, checker
    loop Evaluate candidate placements
        Planner->>Checker: Check the full proposed trip
        Checker-->>Planner: Feasible or infeasible
    end
    Planner-->>Runner: Ordered visits by day
```

Node.js có sẵn trong dự án và phù hợp để chạy bộ đánh giá JSON tại local. Java/Spring Boot tiếp tục phục vụ luồng ứng dụng. Baseline nối cuối ngày là đối chứng dễ tái lập. Thuật toán TravelMate có thể xét các vị trí chèn khác để đánh giá lợi ích khi giữ cùng dữ liệu, thứ hạng và bộ kiểm tra. Cách tổ chức theo Strategy cho phép bộ chạy thay thuật toán mà vẫn giữ bộ ca và phương pháp đánh giá chung.

### Kiểm thử TECH-02

```powershell
node --test evaluation/*.test.mjs
```

| Bước | Kết quả quan sát |
| --- | --- |
| Red | Bốn test baseline thất bại khi hàm chỉ trả lịch trống. |
| Green | Bốn test qua sau khi thêm duyệt ngày, thử nối và kiểm tra lịch đề xuất. |
| Refactor | Duyệt từng ngày cùng chỉ số bằng `entries()`. Chạy lại test baseline và bộ ca TECH-08. |

Test baseline dùng bộ kiểm tra giả để cô lập hành vi thử vị trí. Test HTTP adapter trong backend xác minh định dạng yêu cầu và phản hồi. Khi chạy đối chứng, truyền thứ hạng từ US-05 và dùng cùng một bộ kiểm tra cho cả hai thuật toán.

## Kiểm tra vi phạm lịch

Bộ đánh giá dùng API `POST /api/itineraries/check` với JSON `{ "fixture": ..., "plan": [...] }`. API gọi use case Java để chạy quy tắc trong domain. `fixture` dùng cấu trúc bộ ca ở trên. Mỗi ngày trong `plan` có `date` và một trong hai trường: `attractionIds` để thử xếp theo giờ hợp lệ sớm nhất, hoặc `visits` gồm `attractionId` và `start` theo định dạng `HH:mm` để kiểm tra lịch đã có giờ. [Màn hình chỉnh lịch đã lưu](../README.md#mở-sửa-và-lưu-lịch-trong-sqlite) gọi cùng use case với dữ liệu chuyến lấy từ SQLite.

Mỗi ngày trong `fixture.trip.days` có thể khai báo `startPointId` riêng. Nếu ngày bỏ trường này, API dùng `fixture.trip.startPointId`. Có thể bỏ điểm xuất phát cấp chuyến khi mọi ngày đều có điểm xuất phát riêng. Khai báo các chặng đầu theo đúng hướng từ điểm xuất phát của từng ngày. Các khung giờ mở cửa trong cùng ngày được phép tiếp giáp. Nếu chúng chồng lấn, API trả HTTP 400.

Sau khi khởi động backend, bộ đánh giá có thể gọi trực tiếp adapter HTTP trong [itinerary-checker.mjs](itinerary-checker.mjs).

```javascript
import { buildBaseline } from './evaluation/baseline.mjs'
import { createItineraryChecker } from './evaluation/itinerary-checker.mjs'

const checker = createItineraryChecker('http://localhost:8080')
const plan = await buildBaseline(fixture, rankedAttractionIds, checker.isFeasible)
const violations = await checker.checkItinerary(fixture, plan)
```

API trả `{ "violations": [...] }` cho đề xuất có cấu trúc hợp lệ. Lỗi của lượt hoặc chặng gồm ngày, mã điểm và số thứ tự lượt. Lỗi thiếu thời gian di chuyển kèm số phút thiếu. Quá khung giờ được báo một lần cho mỗi ngày, và vượt ngân sách được báo ở cấp chuyến. Với lịch tự xếp, chặng thiếu làm giờ đến chưa xác định. Bộ kiểm tra vẫn báo điểm đóng cửa hoặc khung giờ không đủ cho lượt nếu có thể kết luận từ dữ liệu sẵn có.

Lịch rỗng hợp lệ về cấu trúc trả 0 vi phạm. Theo BR-22, `isFeasible` trả `false` khi toàn chuyến chưa có lượt tham quan. API kiểm tra đề xuất trong request và không lưu chuyến đi. Xem [minh chứng US-06](../docs/us-06-verification.md) để chạy lại các ca hồi quy.
