# TravelMate

TravelMate là đồ án web lập kế hoạch du lịch theo sở thích, thời gian và ngân sách. REST API Java và giao diện React hỗ trợ khám phá điểm tham quan, lưu lịch từ gợi ý và quản trị danh mục.

| Thư mục | Công nghệ | Cổng mặc định |
| --- | --- | --- |
| `backend/` | Java 21, Spring Boot, Maven, H2 | 8080 |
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

### Gợi ý và lịch đã lưu

Trong **Gợi ý**, nhập nhóm sở thích nếu cần rồi bấm **Tạo gợi ý mới**. Chọn các điểm tham quan, đặt tên lịch và bấm **Lưu lịch**. Lịch giữ thông tin của từng điểm tại thời điểm lưu và vẫn mở được sau khi điểm tham quan hoặc điểm đến ngừng sử dụng.

Mở lại từ **Lịch đã lưu** trong cùng trình duyệt hoặc từ đường dẫn của lịch. Danh sách liên kết nằm trong trình duyệt và nội dung lịch nằm trong cơ sở dữ liệu. Ai có đường dẫn đều có thể mở lịch.

### Quản trị danh mục

Đặt mã truy cập quản trị trước khi khởi động backend. Ví dụ trên PowerShell, chạy trong thư mục `backend/`.

```powershell
$env:TRAVELMATE_CATALOG_ADMIN_TOKEN = [guid]::NewGuid().ToString('N')
$env:TRAVELMATE_CATALOG_ADMIN_TOKEN
mvn spring-boot:run
```

Nhập mã vừa tạo tại [Quản trị danh mục](http://localhost:5173/quan-tri). Mã có hiệu lực trong phiên chạy backend đó. Nếu thiếu biến môi trường, backend vô hiệu hóa API quản trị. Khi tự gọi API quản trị, gửi mã trong header `X-Catalog-Admin-Token`.

Danh mục được lưu mặc định tại `backend/data/travelmate.mv.db` khi chạy từ `backend/`. Điểm đến và ba điểm tham quan mẫu ở Đà Nẵng được tạo khi khởi tạo cơ sở dữ liệu.

### Nguồn ảnh

- Ảnh Cầu Rồng do Daderot chụp, được chuyển sang WebP từ [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Dragon_Bridge_at_night_(Danang)_-_DSC02098.JPG), giấy phép [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/).
- Ảnh Mỹ Khê, Bảo tàng Đà Nẵng và Chợ Cồn là hình minh họa tạo bằng AI.

## REST API

| Phương thức | Đường dẫn | Kết quả |
| --- | --- | --- |
| GET | `/api/health` | Trạng thái API |
| GET | `/api/attractions` | Điểm tham quan đang sử dụng thuộc điểm đến đang sử dụng |
| GET | `/api/suggestions?interest=...` | Gợi ý điểm tham quan đang sử dụng, có thể lọc theo nhóm sở thích |
| GET | `/api/attractions/{id}` | Chi tiết theo ID để hiển thị lượt tham quan đã lưu, kể cả sau khi ngừng sử dụng |
| POST | `/api/itineraries` | Lưu lịch từ `title` và danh sách `attractionIds` theo thứ tự tham quan |
| GET | `/api/itineraries/{id}` | Mở lại lịch với dữ liệu tại thời điểm lưu |
| GET | `/api/admin/catalog` | Toàn bộ điểm đến và điểm tham quan, kèm trạng thái |
| POST | `/api/admin/catalog/{destinations\|attractions}` | Thêm điểm đến hoặc điểm tham quan |
| PUT | `/api/admin/catalog/{destinations\|attractions}/{id}` | Sửa điểm đến hoặc điểm tham quan |
| POST | `/api/admin/catalog/{destinations\|attractions}/{id}/deactivate` | Ngừng sử dụng và giữ bản ghi theo ID |

## Kiến trúc backend

Backend dùng Hexagonal Architecture (Ports and Adapters), với `domain`, `application` và `adapter` nằm trực tiếp dưới `vn.travelmate`.

| Package trong `vn.travelmate` | Trách nhiệm |
| --- | --- |
| `domain` | Mô hình và quy tắc dữ liệu của điểm đến, điểm tham quan và lịch đã lưu |
| `application.port.in` | Hợp đồng truy vấn, quản trị danh mục và lưu, mở lại lịch |
| `application.service` | Thực thi use case và gọi port lấy dữ liệu |
| `application.port.out` | Hợp đồng lưu trữ danh mục và lịch |
| `adapter.in.web` | REST controller nhận HTTP và chuyển kết quả thành JSON |
| `adapter.out.jdbc` | Adapter JDBC đọc và lưu danh mục và lịch trong H2 |
| `adapter.config` | Cấu hình Spring để nối use case với adapter lưu trữ |

```text
React → REST controller → ListAttractionsUseCase
                                ↑ implements
                         ListAttractionsService → AttractionCatalog
                                                       ↑ implements
                                               JdbcAttractionCatalog
```

`domain` và `application` dùng Java thuần. Khi thêm PostgreSQL, triển khai `AttractionCatalog` trong `adapter.out` và chọn adapter đó tại `CatalogConfiguration`. Khi làm tính năng lập lịch, đặt quy tắc giờ mở cửa, thời gian và ngân sách trong `domain`, còn use case lập lịch nằm trong `application`. Tích hợp AI điền biểu mẫu qua một port trong `application.port.out` và triển khai port trong `adapter.out`.

## Build

- Backend, chạy `mvn package` trong `backend/`. Maven xuất JAR trong `backend/target/`.
- Frontend, chạy `npm run build` trong `frontend/`. Vite xuất web tĩnh vào `frontend/dist/`. Khi triển khai, cấu hình máy chủ chuyển `/api` sang backend và phục vụ `index.html` cho `/quan-tri`, `/goi-y`, `/lich-trinh` và `/lich-trinh/{id}`.

Các phần nghiệp vụ trong backlog như PostgreSQL, đăng nhập, thuật toán lập lịch theo ràng buộc và AI điền biểu mẫu sẽ được tích hợp ở các sprint sau.

## Tạo repo GitHub

Tạo một repository trống trên GitHub, rồi chạy các lệnh sau từ thư mục `TravelMate`. Thay URL ví dụ bằng URL repo của nhóm.

```sh
git init -b main
git add .
git commit -m "chore: scaffold TravelMate Java and React"
git remote add origin https://github.com/YOUR-ORG/travelmate.git
git push -u origin main
```
