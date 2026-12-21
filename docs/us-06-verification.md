# US-06 — Minh chứng triển khai và tự review

Nhánh `feature/us-06-itinerary-checker` cập nhật bộ kiểm tra cho [issue #6](https://github.com/Duc-Debug/TravelMate/issues/6) và [PR #42](https://github.com/Duc-Debug/TravelMate/pull/42). AC1–AC4 và BR-06, BR-07, BR-12, BR-22 được đối chiếu với [backlog V2](../TravelMate_Scrum_Backlog_V2.xlsx).

## Bước 02 — Kiểm chứng

| Mục | Minh chứng kiểm thử | Kết quả |
| --- | --- | --- |
| AC1 | `acceptsExactClosingDailyLimitAndBudget` dùng lượt kết thúc đúng giờ đóng và giới hạn ngày, tổng phí đúng ngân sách. | Không có vi phạm. |
| AC2 | `reportsOpeningDayAndBudgetViolationsAtTheirOwnScope` dùng lượt quá một phút và ngân sách thiếu 1 VND. Chrome đổi giờ của bảo tàng và thêm điểm bị vượt ngân sách. | Lỗi giờ mở gắn theo lượt, lỗi giới hạn gắn theo ngày, lỗi chi phí gắn theo chuyến. |
| AC3 | `reportsMissingDirectedLegAndDuplicateTogether` kiểm tra A → B → A khi thiếu B → A. `checksIndependentOpeningAndDayLimitsAfterAnUnknownArrival` kiểm tra các lượt tiếp theo khi thiếu chặng đầu. | Báo cả lặp điểm lẫn chặng thiếu. Vẫn báo giờ mở và giới hạn ngày khi xác định được. |
| AC4 | `reportsTheExactTravelShortfall` dùng A kết thúc 10:00, B bắt đầu 10:05, chặng A → B dài 15 phút. | Báo đúng chặng và thiếu 10 phút. |
| BR-06 | `rejectsOverlappingOpeningWindowsInEitherOrder` và `allowsAdjacentOpeningWindowsInEitherOrder`. | Khung chồng lấn trả 400. Khung tiếp giáp trả 200. |
| BR-07 và điểm xuất phát | `checksFirstLegFromEachDaysOwnStartPoint` dùng điểm xuất phát mặc định ngày đầu, điểm khác ngày thứ hai và kiểm tra thêm cách khai báo riêng cho cả hai ngày. | Báo thiếu 10 phút từ điểm xuất phát của ngày thứ hai trong cả hai cách khai báo. |
| BR-22 | `an empty itinerary has zero violations and is infeasible` kiểm tra danh sách ngày rỗng, các ngày không có lượt và ngày sau có lượt. | Lịch rỗng có 0 vi phạm với `isFeasible = false`. Có ít nhất một lượt hợp lệ thì khả thi. |

### Nhật ký Red, Green và Refactor

| Bước | Kết quả quan sát |
| --- | --- |
| Red | 3/12 test Java thất bại ở kiểm tra khung chồng lấn, điểm xuất phát từng ngày và các lượt sau chặng thiếu. 1/4 test Node thất bại vì lịch rỗng bị đánh giá khả thi. |
| Green | 12/12 test Java của policy và HTTP adapter đạt. 13/13 test Node của bộ đánh giá và API client React đạt. |
| Refactor | Đưa phép tính độ dài và phần giao giữa hai khung giờ vào `Window`, rồi chạy lại `clean verify`. Toàn bộ 18 test Java đạt. |

Nhật ký Red ghi nhận các ca hồi quy bổ sung khi xử lý review. Minh chứng biên của T1 là các ca AC1–AC2 đang có trong bộ kiểm thử.

Chạy lại từ thư mục gốc dự án. Trên Windows, chạy lệnh trong khối này bằng PowerShell.

```powershell
mvn -f backend/pom.xml "-Dtest=ItineraryViolationPolicyTest,ItineraryCheckApiTest" test
mvn -f backend/pom.xml clean verify
node --test evaluation/*.test.mjs frontend/src/features/planner/api/itineraryApi.test.js
npm --prefix frontend run build
git diff --check
```

Các bước thao tác trên trình duyệt có trong [README](../README.md#mở-sửa-và-lưu-lịch-trong-sqlite).

Build React và 13 test Node đạt. Chrome đăng nhập, mở lịch mẫu, đổi giờ, đổi thứ tự, thêm và xóa lượt trên bản build React chạy qua Vite với Spring Boot thật. Cảnh báo biến mất khi sửa lịch. Luồng lỗi kết nối, thử lại và màn hình rộng 390 px cũng đạt. Baseline chạy qua API Java trên đủ 20 fixture. `SC-01` giữ lượt A. `SC-20` trả lịch trống có 0 vi phạm và không khả thi.

## Bước 03 — Tự review

| Hạng mục | Kết quả |
| --- | --- |
| T1–T4 | Có test biên, ca lỗi có vị trí, hồi quy cho các phát hiện trong PR và nhật ký TDD ở trên. |
| Hexa | DTO và kiểm tra dữ liệu đầu vào thuộc HTTP adapter. Quy tắc giờ và chặng nằm trong Java domain. React và bộ đánh giá gọi cùng endpoint. |
| Tương thích | Ngày không có điểm xuất phát riêng dùng điểm cấp chuyến. Chặng thiếu vẫn giữ trạng thái chưa xác định, không suy ra từ chiều ngược. |
| Ba phạm vi cảnh báo | Trình duyệt hiển thị lỗi theo lượt, ngày hoặc toàn chuyến. Ca lỗi kết nối có nút thử lại. |
| Phụ thuộc US-02 và US-03 | Hợp đồng checker đã nhận nhiều khung mở, chặng có hướng và điểm xuất phát từng ngày. Màn hình hiện dùng dữ liệu mẫu. Còn cần xác nhận tích hợp với luồng dữ liệu thật của hai story. |

**Kết luận tự review** Sẵn sàng gửi lại phần sửa để review. DoD còn chờ xác nhận tích hợp US-02/US-03, CI trên PR và xác nhận của nhóm. Giữ tham chiếu `Related to #6` trong mô tả PR.
