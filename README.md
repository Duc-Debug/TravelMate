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

## API mẫu

| Phương thức | Đường dẫn | Kết quả |
| --- | --- | --- |
| GET | `/api/health` | Trạng thái API |
| GET | `/api/attractions` | Danh sách điểm tham quan mẫu, nhóm sở thích, thời lượng và chi phí ước tính |

## Kiến trúc backend

Backend dùng Hexagonal Architecture (Ports and Adapters), với `domain`, `application` và `adapter` nằm trực tiếp dưới `vn.travelmate`.

| Package trong `vn.travelmate` | Trách nhiệm |
| --- | --- |
| `domain` | Mô hình nghiệp vụ `Attraction` |
| `application.port.in` | Hợp đồng truy vấn danh mục `ListAttractionsUseCase` |
| `application.service` | Thực thi use case và gọi port lấy dữ liệu |
| `application.port.out` | Hợp đồng lấy dữ liệu `AttractionCatalog` |
| `adapter.in.web` | REST controller nhận HTTP và chuyển kết quả thành JSON |
| `adapter.out.memory` | Adapter lấy dữ liệu mẫu trong bộ nhớ |
| `adapter.config` | Cấu hình Spring để nối use case với adapter lưu trữ |

```text
React → REST controller → ListAttractionsUseCase
                                ↑ implements
                         ListAttractionsService → AttractionCatalog
                                                       ↑ implements
                                               InMemoryAttractionCatalog
```

`domain` và `application` dùng Java thuần. Khi thêm PostgreSQL, triển khai `AttractionCatalog` trong `adapter.out` và chọn adapter đó tại `CatalogConfiguration`. Khi làm tính năng lập lịch, đặt quy tắc giờ mở cửa, thời gian và ngân sách trong `domain`, còn use case lập lịch nằm trong `application`. Tích hợp AI điền biểu mẫu qua một port trong `application.port.out` và triển khai port trong `adapter.out`.

## Build

- Backend, chạy `mvn package` trong `backend/`. Maven xuất JAR trong `backend/target/`.
- Frontend, chạy `npm run build` trong `frontend/`. Vite xuất web tĩnh vào `frontend/dist/`. Khi triển khai, cấu hình máy chủ chuyển `/api` sang backend.

Dữ liệu hiện nằm trong bộ nhớ và phục vụ chạy thử. Các phần nghiệp vụ trong backlog như PostgreSQL, đăng nhập, lưu chuyến đi, thuật toán lập lịch và AI điền biểu mẫu sẽ được tích hợp ở các sprint sau.

## Tạo repo GitHub

### CI/CD và bảo vệ nhánh

[GitHub Actions](.github/workflows/ci-cd.yml) chạy `Backend` và `Frontend` trên PR vào `develop` hoặc `main`, khi push vào hai nhánh này, và khi push tag `v*`. Backend chạy Maven verify và gọi thử `/api/health` và `/api/attractions`. Frontend chạy `npm ci` và `npm run build`. Check `Branch Flow` cho phép các nhánh theo [quy ước đặt tên](docs/issue-workflow.md#2-gợi-ý-hoặc-tạo-nhánh) mở PR vào `develop`. PR vào `main` xuất phát từ `develop` của repo.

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
