# Đặc tả yêu cầu TravelMate

TravelMate giúp khách tự lập kế hoạch tham quan theo thời gian, ngân sách và sở thích. Các yêu cầu nền tảng US-01 đến US-05 được bổ sung bằng ma trận nghiệm thu Sprint 3 ở cuối tài liệu. Nguồn yêu cầu là [Product Backlog V2](../TravelMate_Scrum_Backlog_V2.xlsx).

## Vai trò

- **Khách chưa đăng nhập** nhận yêu cầu đăng nhập khi truy cập kế hoạch riêng.
- **Khách du lịch** tạo chuyến, quản lý chuyến của mình và xem gợi ý phù hợp.
- **Quản trị viên** cập nhật danh mục, giờ mở cửa và thời lượng di chuyển.

## Yêu cầu và cách kiểm tra

| Mã | Yêu cầu | Tiêu chí kiểm tra chính | Mô hình UML |
| --- | --- | --- | --- |
| [US-01](https://github.com/Duc-Debug/TravelMate/issues/1) | Quản trị viên thêm, sửa và ngừng sử dụng thành phố, điểm tham quan. Điểm có nhóm sở thích, thời lượng dương và chi phí không âm. | Từ chối giá trị sai và báo đúng trường. Loại dữ liệu ngừng sử dụng khỏi chuyến hoặc gợi ý mới. Lịch đã lưu vẫn đọc được. | `City`, `Attraction` |
| [US-02](https://github.com/Duc-Debug/TravelMate/issues/2) | Quản trị viên khai báo giờ mở cửa và thời lượng chặng giữa các điểm. Một ngày có thể đóng cửa hoặc có nhiều khung mở cửa. | Từ chối khung đảo thứ tự, khung chồng lấn và số phút di chuyển âm. Phân biệt chặng thiếu dữ liệu với chặng có thời lượng bằng 0. | `OpeningWindow`, `TravelLeg` |
| [US-03](https://github.com/Duc-Debug/TravelMate/issues/3) | Khách chọn thành phố đang hoạt động, lưu ngày đi, điểm xuất phát và khung giờ của từng ngày, trọng số sở thích 1–5 và ngân sách VND. Chấp nhận ngân sách 0. | Mở lại giữ đủ dữ liệu. Chỉ hiển thị điểm xuất phát của thành phố đã chọn. Báo đúng trường khi dữ liệu sai và giữ dữ liệu người dùng đã nhập. | `Trip`, `TripDay`, `DeparturePoint`, `InterestWeight` |
| [US-04](https://github.com/Duc-Debug/TravelMate/issues/4) | Máy chủ xác thực phiên, kiểm tra chủ chuyến và quyền quản trị tại từng yêu cầu. | Người dùng đọc, sửa, mở lại được chuyến của mình. Yêu cầu truy cập chéo bị từ chối và dữ liệu không đổi. Chỉ quản trị viên sửa được danh mục. Phiên thiếu hoặc hết hạn không nhận dữ liệu chuyến riêng. | `Account`, `Session`, `Trip` |
| [US-05](https://github.com/Duc-Debug/TravelMate/issues/5) | Xếp hạng điểm theo sở thích và chi phí. Hiện lý do khớp, thời lượng, chi phí, mô tả và giờ mở cửa. | Cùng đầu vào cho cùng thứ tự, kể cả khi bằng điểm. Hiển thị thông báo khi không có kết quả. | `RankedAttraction`, `Attraction`, `OpeningWindow`, `InterestWeight` |

Xem [sơ đồ use case và sơ đồ lớp](uml.md) để đối chiếu các mã trên. Các use case và lớp mục tiêu bao gồm phần dự kiến triển khai trong từng US.

## Nền tảng và cách xác minh

- Backend Java 21 dùng Hexagonal Architecture. Frontend React gọi API qua Vite. Các thông tin chạy local nằm trong [README](../README.md).
- SQLite khởi tạo danh mục Đà Nẵng, ba điểm tham quan và một chặng mẫu. Kiểm tra `GET /api/attractions` và test khởi tạo dữ liệu trong `SessionApiTest`.
- [TravelMate Sprint Board](https://github.com/users/Duc-Debug/projects/2) dùng để theo dõi [TECH-01](https://github.com/Duc-Debug/TravelMate/issues/19) và các US. [GitHub Actions](https://github.com/Duc-Debug/TravelMate/actions/workflows/ci-cd.yml) hiển thị từng lượt kiểm tra và SHA liên quan.

## Truy vết bản tích hợp Sprint 3

| Mã và AC | Hành vi kiểm chứng | Minh chứng |
| --- | --- | --- |
| US-04, US-10, US-18 | Chỉ chủ chuyến được sửa, chốt và mở lịch riêng. Quyền quản trị danh mục không cấp quyền này. | SavedItineraryConfirmApiTest, SessionApiTest |
| US-13 | Khách kiểm tra đề xuất AI trước khi lưu. Dữ liệu thiếu hoặc mơ hồ cần được xác nhận. | TripPrefillApiTest |
| TECH-05-AC1 · BR-02, BR-24 | Chỉ quản trị viên được ghi ngoại lệ. Ngày đóng cửa không có khung giờ. Mở lịch cũ vẫn thấy lượt kèm cảnh báo khi kiểm tra. | TripLifecycleIntegrationTest |
| TECH-05-AC2 | Giờ tuần tiếp tục áp dụng các ngày khác. Bỏ ngoại lệ khôi phục giờ trong lịch. | [Hồi quy ngày](evidence/closures.json) |
| TECH-03-AC1 · BR-22 | Kiểm thử vòng đời chuyến hai ngày. Mỗi loại lỗi chỉ đếm một lần cho mỗi đối tượng. | TripLifecycleIntegrationTest, ItineraryViolationPolicyTest |
| TECH-03-AC2 | Bốn nhóm yêu cầu AI và lịch sử review, sửa lỗi, chạy lại. | [Kết quả và phần còn mở](verification-sprint-3.md) |
| TECH-04-AC1, AC2 | Ít nhất 19/20 lần ≤ 3 giây. 18/20 không đạt. | [Nhật ký](evidence/performance.json), performance.test.mjs |
| US-11 · BR-20–23 | Hai phương pháp dùng cùng đầu vào và bộ kiểm tra, nêu riêng lịch trống. | [20 cặp](evidence/comparison.md) |
| TECH-06-AC1–3 | Báo cáo, slide, demo, đóng góp và sơ đồ phải khớp bản giao. | [Danh sách kiểm tra](handover/demo.md), [UML](uml.md) |

Nhóm đánh giá chỉ dùng dữ liệu mô phỏng. Người tiếp nhận dùng cấu hình của mình. Nhóm phát triển không có quyền quản trị ứng dụng mặc định.
