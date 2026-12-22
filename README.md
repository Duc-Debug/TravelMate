# TravelMate

TravelMate là đồ án web lập kế hoạch du lịch theo sở thích, thời gian và ngân sách. Repo này khởi đầu với REST API Java và giao diện React hiển thị, lọc danh mục điểm tham quan mẫu ở Đà Nẵng.

| Thư mục | Công nghệ | Cổng mặc định |
| --- | --- | --- |
| `backend/` | Java 21, Spring Boot, Maven | 8080 |
| `frontend/` | React, JavaScript, Vite | 5173 |

## Chạy local

Cài JDK 21, Maven 3.9 trở lên và Node.js 22.12 trở lên hoặc Node.js 20 từ 20.19. Có thể kiểm tra JDK Maven đang sử dụng bằng `mvn -v`.

Terminal 1 tại thư mục dự án

```sh
cd backend
mvn spring-boot:run
```

Terminal 2 tại thư mục dự án

```sh
cd frontend
npm ci
npm run dev
```

Mở [TravelMate trên localhost](http://localhost:5173). Vite chuyển các yêu cầu `/api` tới backend. Khi đổi cổng backend, đặt biến `PORT` cho Java và chỉnh `TRAVELMATE_API_PROXY` trong `frontend/.env.local` theo mẫu `frontend/.env.example`.

## SQLite và dữ liệu mẫu

Khi chạy backend bằng `mvn spring-boot:run`, ứng dụng tạo cơ sở dữ liệu SQLite và nạp danh mục Đà Nẵng gồm ba điểm tham quan và một chặng đi thử. Mở `/api/attractions` để kiểm tra danh mục. Khởi động lại với cùng tệp SQLite giữ nguyên dữ liệu đã lưu.

### Tài khoản mẫu

Bật dữ liệu mẫu trước khi chạy backend để thử đăng nhập. Ví dụ PowerShell chạy từ thư mục `backend/`. Hãy nhập hai mật khẩu khác nhau khi được nhắc.

```powershell
$env:TRAVELMATE_DEMO_ENABLED = 'true'
$env:TRAVELMATE_DEMO_TRAVELER_PASSWORD = Read-Host 'Mật khẩu khách mẫu' -MaskInput
$env:TRAVELMATE_DEMO_ADMIN_PASSWORD = Read-Host 'Mật khẩu quản trị viên mẫu' -MaskInput
mvn spring-boot:run
```

- `traveler@example.test` mở danh sách chuyến của khách, gồm một lịch Đà Nẵng đã lưu.
- `admin@example.test` quản lý thành phố và điểm tham quan.
- `TRAVELMATE_SQLITE_PATH` mặc định là `travelmate.sqlite3` trong thư mục chạy backend. Dữ liệu mẫu chỉ được thêm khi bật `TRAVELMATE_DEMO_ENABLED`. Nạp lại vào cùng tệp giữ nguyên tài khoản, mật khẩu đã băm và lịch hiện có. Dùng đường dẫn đến một tệp SQLite mới nếu cần bộ dữ liệu mẫu mới.
- `TRAVELMATE_SESSION_LIFETIME` mặc định là `30m` kể từ khi đăng nhập. Phiên nằm phía máy chủ và kết thúc khi đăng xuất, hết hạn hoặc backend khởi động lại. Tài khoản và lịch vẫn nằm trong SQLite.
- Chỉ dùng tài khoản mẫu cho local/test. Khi chạy qua reverse proxy HTTPS, cấu hình máy chủ nhận diện HTTPS từ proxy tin cậy để cookie phiên có cờ `Secure`.

### Mở, sửa và lưu lịch trong SQLite

Để tạo lại lịch theo yêu cầu đã lưu (US-31), mở bản nháp liên kết và chọn **Tạo lại và xem trước**. Nếu còn chỉnh sửa chưa lưu, hãy lưu nháp trước. Ứng dụng xếp hạng lại theo sở thích và ngân sách đã lưu, sinh lịch và kiểm tra phương án. Ô thử ngân sách trong bảng tổng hợp chỉ dùng để xem thử.

Chọn **Hủy** để giữ lịch cũ hoặc **Thay bản nháp** để lưu phương án mới một lần. Lịch vẫn là bản nháp cho đến khi chọn **Xác nhận lịch**. Nếu không có lượt phù hợp hoặc sinh lịch gặp lỗi, ứng dụng giữ nguyên lịch cũ. Nếu lịch đã thay đổi ở phiên khác hoặc mất kết nối khi lưu, hãy mở lại lịch để kiểm tra trước khi thử tiếp.

Với chuyến tạo từ biểu mẫu yêu cầu, chọn **Mở lịch trình** trên trang chi tiết để mở bản nháp liên kết. Để sửa ngày, giờ, điểm xuất phát, ngân sách hoặc sở thích, chọn **Sửa yêu cầu**. Khi lưu, ứng dụng cập nhật gợi ý và kiểm tra lại lịch bằng US-06. Lịch đã xác nhận trở về bản nháp khi yêu cầu thay đổi. Nếu khung ngày mới loại bỏ lượt tham quan, hãy chọn **Hủy thay đổi** để giữ lịch cũ hoặc xác nhận bỏ lượt trước khi lưu.

Lịch liên kết dùng giờ mở cửa và chặng do quản trị viên cấu hình trong danh mục. Với yêu cầu chuyến được lưu trước tính năng này, lần cập nhật đầu tiên tạo bản nháp liên kết. Các lịch mẫu SQLite mở độc lập như các bước dưới đây.

1. Đăng nhập với `traveler@example.test` và chọn **Mở lịch trình** trên chuyến **Một ngày ở Đà Nẵng**.
2. Đổi giờ bắt đầu của Bảo tàng Điêu khắc Chăm từ **09:00** thành **16:45**. Giao diện báo vi phạm giờ mở cửa và khung giờ ngày.
3. Chọn **Lưu bản nháp**. Quay lại danh sách rồi mở chuyến để thấy giờ **16:45** và các cảnh báo được tính lại.
4. Sửa giờ thành **09:30**, thêm **Chợ Hàn** lúc **10:45** và lưu lại. Mở trang lại để kiểm tra cả hai lượt.

Để thử chuyển lượt giữa các ngày, mở chuyến **Hai ngày ở Đà Nẵng** của tài khoản mẫu. Trong ngày 05/06, chọn ngày 06/06 ở mục **Chuyển sang ngày**, rồi bấm **Chuyển lượt**. Lượt 60 phút giữ giờ 09:00, chuyển sang cuối danh sách ngày 06/06 và vượt khung giờ 09:00–09:20. Kiểm tra cảnh báo ở ngày đích, tổng hợp của hai ngày, rồi lưu bản nháp và mở lại để đối chiếu.

Backend tự dùng giờ mở cửa, các chặng và ngân sách của chuyến để kiểm tra. Bản nháp có thể lưu khi còn cảnh báo. Nếu phiên khác đã thay đổi lịch, mở lại chuyến để lấy phiên bản mới nhất.

Khi khởi động, SQLite tạo bảng `saved_trip_itineraries` bổ sung cho chuyến đã lưu. Bản ghi mẫu Đà Nẵng ban đầu được bổ sung dữ liệu có cấu trúc tự động. Các chuyến cũ chỉ có văn bản vẫn hiển thị phần tóm tắt gốc.

## API

| Phương thức | Đường dẫn | Kết quả |
| --- | --- | --- |
| GET | `/api/health` | Trạng thái API |
| GET | `/api/attractions` | Điểm đang hoạt động thuộc thành phố đang hoạt động, gồm cả `cityId` |
| POST | `/api/recommendations` | Xếp hạng điểm tham quan theo thành phố, ngân sách và trọng số sở thích ([chi tiết](docs/us-05-recommendations-api.md)) |
| GET | `/api/interests` | Nhóm sở thích gồm `id` và `name` dùng để chọn và lọc điểm |
| GET | `/api/cities` | Thành phố đang hoạt động |
| POST | `/api/cities`, `/api/attractions` | Thêm thành phố hoặc điểm, trả `201` |
| PUT | `/api/cities/{id}`, `/api/attractions/{id}` | Sửa thành phố hoặc điểm, trả `200` |
| PATCH | `/api/cities/{id}`, `/api/attractions/{id}` | Ngừng sử dụng với `{"active":false}`, trả `204` |
| GET, PUT | `/api/attractions/{id}/closures` | Xem danh sách ngày nghỉ riêng. Quản trị viên gửi `{"date":"2027-06-02","closed":true}` cùng `X-TravelMate-Request: 1`. Gửi `false` để bỏ ngoại lệ. Trả danh sách ngày ISO tăng dần. |
| GET, PUT | `/api/attractions/{id}/opening-hours` | Đọc và cập nhật nhiều khung giờ mở cửa theo thứ hoặc ngày nghỉ |
| GET, POST | `/api/cities/{cityId}/start-points` | Đọc và thêm điểm xuất phát thuộc thành phố (`201` khi tạo) |
| GET, PUT | `/api/cities/{cityId}/travel-legs` | Đọc và cập nhật chặng di chuyển có hướng (phân biệt thiếu chặng với `0` phút) |
| POST | `/api/accounts` | Khách chưa đăng nhập gửi JSON `email` và `password` để tạo tài khoản. Trả `201` khi tạo thành công và `409 EMAIL_ALREADY_REGISTERED` nếu email đã tồn tại. |
| POST | `/api/session` | Nhận JSON `email`, `password`. Trả `email`, `role`, `expiresAt` và cookie phiên khi thành công |
| GET | `/api/session` | Trả danh tính, vai trò và thời điểm hết hạn của phiên hiện tại |
| DELETE | `/api/session` | Hủy phiên hiện tại, xóa cookie phiên và trả `204` |
| GET | `/api/trip-requirements/options` | Danh sách thành phố đang hoạt động, các điểm xuất phát theo thành phố và nhóm sở thích. |
| POST | `/api/trip-requirements` | Lưu yêu cầu chuyến của tài khoản khách trong phiên. Gửi header `X-TravelMate-Request: 1`. |
| POST | `/api/trip-requirements/prefill` | Nhận JSON `description` bằng tiếng Việt và trả đề xuất cùng các trường cần kiểm tra. Yêu cầu phiên khách và header `X-TravelMate-Request: 1`. |
| GET | `/api/trip-requirements`, `/api/trip-requirements/{id}` | Liệt kê hoặc mở lại yêu cầu chuyến của tài khoản khách hiện tại. |
| PUT | `/api/trip-requirements/{id}` | Cập nhật yêu cầu của chủ chuyến. Nhận `{ revision, requirements, allowVisitRemoval }`, cần header `X-TravelMate-Request: 1`. Trả yêu cầu đã lưu và cảnh báo US-06. Ngày mới làm mất lượt trả `409 VISITS_WOULD_BE_REMOVED` cho đến khi có xác nhận. |
| GET | `/api/trips` | Trả các chuyến của tài khoản trong phiên, gồm `id`, `title`, `date`, `itinerary`, `editable` và `status` (`DRAFT`, `CONFIRMED`, `SUMMARY`) |
| GET | `/api/trips/{id}` | Trả một chuyến đã lưu thuộc tài khoản trong phiên. Chuyến không tồn tại hoặc ngoài quyền trả `404`. |
| PUT | `/api/trips/{id}` | Cập nhật chuyến của tài khoản trong phiên bằng JSON `title`, `date` (`YYYY-MM-DD`), `itinerary`. Gửi `X-TravelMate-Request: 1`. Chuyến không tồn tại hoặc ngoài quyền trả `404`. |
| GET | `/api/trips/{tripId}/itinerary` | Mở lịch có cấu trúc của khách sở hữu chuyến, kèm phiên bản và danh sách điểm |
| POST | `/api/trips/{tripId}/itinerary/check` | Kiểm tra `{ revision, plan }` theo dữ liệu đã lưu và trả danh sách vi phạm |
| PUT | `/api/trips/{tripId}/itinerary` | Lưu bản nháp `{ revision, plan }`, trả phiên bản mới và danh sách vi phạm. Gửi `X-TravelMate-Request: 1`. |
| POST | `/api/itineraries/check` | Nhận lịch đề xuất và dữ liệu chuyến đi, trả danh sách vi phạm. Xem [hợp đồng kiểm tra lịch](evaluation/README.md#kiểm-tra-vi-phạm-lịch). |

Các thao tác ghi danh mục yêu cầu phiên quản trị viên, JSON và header `X-TravelMate-Request: 1`. Thiếu phiên trả `401`, sai quyền hoặc thiếu header trả `403`, mục không còn hoạt động trả `404`. Lỗi dữ liệu trả `400` kèm `fields`.

- Thành phố nhận `{"name":"Thành phố X"}`. Dùng `id` trả về làm `cityId` khi thêm điểm.
- Khi tạo hoặc sửa điểm, chọn `interestId` từ `GET /api/interests`. API trả cả `interestId` và tên hiển thị `interest`. Chỉ gửi tên như phiên bản cũ sẽ nhận lỗi `400` tại `fields.interestId`.
- Ví dụ điểm tại Đà Nẵng dùng `{"cityId":"danang","name":"Bảo tàng","interestId":"culture","visitMinutes":45,"estimatedCostVnd":0}`. Số phút là số nguyên dương, phí là số nguyên VND không âm. Khi sửa có thể bỏ qua `cityId` để giữ thành phố cũ.
- Ngừng thành phố ẩn các điểm trực thuộc khỏi danh mục đang hoạt động. Nội dung lịch cũ giữ nguyên. Lịch mẫu mới lưu cả tên và phí tại thời điểm tạo. Lịch cũ thiếu phí không tự lấy giá hiện tại.

Gửi `X-TravelMate-Request: 1` với `POST /api/accounts`, `POST /api/session` và `DELETE /api/session`. Đăng ký tạo tài khoản `TRAVELER`. Người dùng đăng nhập riêng qua `/api/session`. API riêng trả `401` với mã `SIGN_IN_REQUIRED` khi thiếu phiên hợp lệ. Sai thông tin đăng nhập trả `401` với mã `INVALID_CREDENTIALS`. Lỗi của các API này có các trường `status`, `code`, `message` và `fields`.

## Tạo chuyến

Trong **Chuyến đi của tôi**, chọn **Tạo chuyến**. Backend dùng dữ liệu mẫu có điểm xuất phát theo thành phố ở Huế và Đà Nẵng. Yêu cầu đã lưu xuất hiện trong **Yêu cầu chuyến đã lưu**.

API tạo yêu cầu nhận `cityId`, `startDate`, `endDate`, `budgetVnd`, `interests` (mã nhóm và trọng số nguyên 1–5) và `days` (mỗi ngày có `date`, `departurePointId`, `startTime`, `endTime`). Ngày có dạng `YYYY-MM-DD`, giờ địa phương có dạng `HH:mm`. Ngân sách 0 hợp lệ. Khi kiểm tra thất bại, `400 INVALID_TRIP_REQUIREMENTS` chứa các trường sai trong `fields`. Tạo thành công trả `201` và địa chỉ đọc lại ở header `Location`.

## Điền trước bằng AI (US-13)

Trong màn hình **Tạo chuyến**, nhập mô tả tiếng Việt, chọn **Phân tích bằng AI**, kiểm tra bản xem trước và chọn **Áp dụng đề xuất**. Ví dụ `Đi Huế ngày 02/06/2027 với 800 nghìn, thích văn hóa`. Những trường chưa rõ được đánh dấu và có thể bổ sung thủ công. Chỉ khi chọn **Lưu chuyến** sau khi duyệt và sửa biểu mẫu thì US-03 mới lưu dữ liệu.

Backend hỗ trợ API Chat Completions trả JSON của OpenAI và dịch vụ có hợp đồng tương thích. Cấu hình biến môi trường trước khi chạy backend (PowerShell):

```powershell
$env:TRAVELMATE_AI_API_KEY = Read-Host 'AI API key' -MaskInput
$env:TRAVELMATE_AI_MODEL = 'gpt-6.1-terra'
```

| Biến môi trường | Giá trị mặc định |
| --- | --- |
| `TRAVELMATE_AI_API_KEY` | Rỗng, tính năng AI trả thông báo chưa cấu hình |
| `TRAVELMATE_AI_ENDPOINT` | `https://api.openai.com/v1/chat/completions` |
| `TRAVELMATE_AI_MODEL` | `gpt-6.1-terra` |
| `TRAVELMATE_AI_TIMEOUT` | `30s` |

Chọn model được endpoint hỗ trợ và có khả năng trả JSON. Khóa nằm ở backend, không đưa vào frontend hoặc Git. Nếu thiếu khóa, hết thời gian chờ hoặc phản hồi sai định dạng, khách vẫn có thể nhập tay và lưu chuyến. Các bài kiểm thử dùng dịch vụ giả lập, không cần khóa thật hay truy cập Internet. Tham khảo [hợp đồng Chat Completions](https://developers.openai.com/api/reference/resources/chat/subresources/completions/methods/create).

## Kiến trúc backend

Backend dùng Hexagonal Architecture (Ports and Adapters), với `domain`, `application` và `adapter` nằm trực tiếp dưới `vn.travelmate`.

| Package trong `vn.travelmate` | Trách nhiệm |
| --- | --- |
| `domain` | Mô hình nghiệp vụ `Attraction` |
| `application.port.in` | Hợp đồng truy vấn danh mục `ListAttractionsUseCase` |
| `application.service` | Thực thi use case và gọi port lấy dữ liệu |
| `application.port.out` | Hợp đồng lấy dữ liệu `AttractionCatalog` |
| `adapter.in.web` | REST controller nhận HTTP và chuyển kết quả thành JSON |
| `adapter.out.sqlite` | Adapter lưu và đọc tài khoản, chuyến đi và danh mục trong SQLite |
| `adapter.config` | Cấu hình Spring để nối use case với adapter lưu trữ |

```text
React → REST controller → ListAttractionsUseCase
                                ↑ implements
                         ListAttractionsService → AttractionCatalog
                                                       ↑ implements
                                               SqliteCatalog
```

`domain` và `application` dùng Java thuần. `SessionConfiguration` nối các use case phiên và danh sách chuyến với adapter SQLite và Servlet. `CatalogConfiguration` nối danh mục với SQLite qua `CatalogStore` và `ManageCatalogUseCase`. Khi làm tính năng lập lịch, đặt quy tắc giờ mở cửa, thời gian và ngân sách trong `domain`, còn use case lập lịch nằm trong `application`. Tích hợp AI điền biểu mẫu qua một port trong `application.port.out` và triển khai port trong `adapter.out`.

## Yêu cầu và thiết kế

Xem [đặc tả yêu cầu](docs/srs.md) và [sơ đồ use case, sơ đồ lớp](docs/uml.md) để đối chiếu US-01 đến US-05 với thiết kế nền tảng.

## Build

- Backend, chạy `mvn test` rồi `mvn package` trong `backend/`. Maven xuất JAR trong `backend/target/`.
- Frontend, chạy `npm run build` trong `frontend/`. Vite xuất web tĩnh vào `frontend/dist/`. Khi triển khai, cấu hình máy chủ chuyển `/api` sang backend.
- Kiểm tra adapter US-06 của frontend bằng `node --test src/features/planner/api/itineraryApi.test.js` trong `frontend/`.

SQLite tự tạo bảng `cities`, `interests` và `attractions` khi khởi động. Bốn nhóm mặc định là Văn hóa, Biển, Thiên nhiên và Ẩm thực. Khi nâng cấp, ứng dụng chuyển tên nhóm cũ sang khóa ngoại `attractions.interest_id` trong một giao dịch, giữ cả nhóm riêng và các điểm đã ngừng. Sao lưu tệp SQLite trước khi nâng cấp nếu cần quay về phiên bản dùng cột `interest`. Danh mục Đà Nẵng có sẵn cả khi tắt tài khoản demo. Khởi động lại không ghi đè thay đổi hoặc kích hoạt lại dữ liệu đã ngừng. SQLite cũng lưu tài khoản, tóm tắt chuyến đi và bản nháp lịch có cấu trúc.

## Tạo repo GitHub

### CI/CD và bảo vệ nhánh

[GitHub Actions](.github/workflows/ci-cd.yml) chạy `Backend` và `Frontend` trên PR vào `develop` hoặc `main`, khi push lên các nhánh, và khi push tag `v*`. Backend chạy Maven verify rồi kiểm tra `/api/health` và danh mục mẫu qua `/api/attractions`. Frontend chạy `npm ci`, `npm run build` và bộ test trong `evaluation/`. Xem kết quả theo SHA trong Actions. Báo cáo Maven và log smoke test có trong artifact `backend-verification-<sha>-<lần-chạy>` khi có dữ liệu để lưu. Check `Branch Flow` cho phép các nhánh theo [quy ước đặt tên](docs/issue-workflow.md#2-gợi-ý-hoặc-tạo-nhánh) mở PR vào `develop`. PR vào `main` xuất phát từ `develop` của repo.

[Ruleset cho develop và main](.github/rulesets/branch-flow.json) yêu cầu PR, nhánh nguồn cập nhật theo nhánh đích, xử lý các trao đổi review và cả ba check đều qua. Số lượt phê duyệt bắt buộc là 0. Khi đưa `develop` lên `main`, dùng **Create a merge commit** để giữ lịch sử chung giữa hai nhánh release. [Tài liệu GitHub Rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/creating-rulesets-for-a-repository)

Để phát hành, tạo tag như `v0.1.0` từ một commit thuộc `main` rồi push tag. Khi hai check thành công, workflow đăng JAR và ZIP giao diện lên GitHub Releases. Bước CD hiện là phân phối bản build qua GitHub Releases. Triển khai website cần chọn nơi chạy backend và nơi phục vụ frontend với đường dẫn `/api` phù hợp.

### Thiết lập Git lần đầu

Tạo một repository trống trên GitHub, rồi chạy các lệnh sau từ thư mục `TravelMate`. Thay URL ví dụ bằng URL repo của nhóm.

```sh
git init -b main
git add .
git commit -m "chore: scaffold TravelMate Java and React"
git remote add origin https://github.com/YOUR-ORG/travelmate.git
git push -u origin main
```

## Bảo trì và nghiệm thu Sprint 3

Khi khởi động, SQLite tạo thêm bảng `attraction_closures` nếu chưa có. Sao lưu SQLite khi ứng dụng đã dừng trước khi nâng cấp. Bản cũ bỏ qua ngoại lệ nên cần khôi phục đúng bản sao và mã tương ứng nếu quay lại trước CR-01.

Trong danh mục, chọn điểm và thêm ngày nghỉ riêng. Khách mở lại chuyến để nhận giờ hiệu lực. Lượt đã lưu vẫn còn và bộ kiểm tra báo ngoài giờ mở cửa. Xem [hồ sơ CR và kiểm thử](docs/verification-sprint-3.md), [báo cáo](docs/handover/report.md) và [kịch bản demo](docs/handover/demo.md).
