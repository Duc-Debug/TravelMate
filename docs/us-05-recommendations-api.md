# US-05 — Hợp đồng API `POST /api/recommendations`

Tài liệu này mô tả hợp đồng HTTP cho chức năng xếp hạng điểm tham quan và xem chi tiết (`US-05`), dùng chung nguồn dữ liệu `AttractionCatalog` với chức năng quản trị danh mục (`US-01`).

## Endpoint

`POST /api/recommendations`

- **Content-Type:** `application/json`
- **Cache-Control:** `no-store`

### Request Body

```json
{
  "city": "Đà Nẵng",
  "budgetVnd": 100000,
  "preferences": [
    { "interest": "Thiên nhiên", "weight": 5 },
    { "interest": "Văn hóa", "weight": 3 }
  ]
}
```

| Trường | Kiểu | Quy tắc nghiệp vụ |
| --- | --- | --- |
| `city` | `string` | Bắt buộc, không rỗng (`BR-11`) |
| `budgetVnd` | `integer` | Bắt buộc, số nguyên `>= 0` VND (`BR-10`, `BR-11`) |
| `preferences` | `array` | Ít nhất 1 phần tử, không trùng `interest` (`BR-09`) |
| `preferences[].interest` | `string` | Bắt buộc, không rỗng |
| `preferences[].weight` | `integer` | Số nguyên từ `1` đến `5` (`BR-09`) |

### Response `200 OK`

```json
{
  "items": [
    {
      "id": "beach",
      "name": "Bãi biển Mỹ Khê",
      "description": "Bãi biển cát trắng dài, thích hợp tắm biển, dạo bộ và thể thao ngoài trời buổi sáng.",
      "city": "Đà Nẵng",
      "interests": ["Thiên nhiên"],
      "matchedInterests": ["Thiên nhiên"],
      "openingHours": "05:00–20:00",
      "visitMinutes": 60,
      "estimatedCostVnd": 0,
      "score": 5
    }
  ],
  "emptyReason": null
}
```

- Thứ tự sắp xếp (`BR-11`): `score` giảm dần → `estimatedCostVnd` tăng dần → `id` tăng dần.
- Khi `items` rỗng (`AC3`), `emptyReason` trả thông báo nguyên nhân (không có điểm hoạt động / không có điểm ở thành phố đã chọn / vượt ngân sách).

### Response `400 Bad Request`

```json
{
  "status": 400,
  "code": "INVALID_INPUT",
  "message": "Kiểm tra thông tin lọc và xếp hạng.",
  "fields": {
    "city": "Thành phố không được để trống.",
    "budgetVnd": "Ngân sách chuyến đi không được âm.",
    "preferences[0].weight": "Trọng số sở thích phải từ 1 đến 5."
  }
}
```

## Phối hợp tích hợp với US-03

- Khi `US-03` lưu yêu cầu chuyến đi (`city`, `budgetVnd`, `preferences` với trọng số `1–5`), frontend hoặc use case tạo chuyến chỉ cần truyền trực tiếp 3 trường này vào `POST /api/recommendations` (hoặc gọi `RankAttractionsUseCase` ở tầng `application`).
- Mọi cập nhật danh mục từ Administrator qua `PUT /api/attractions/{id}` được phản ánh ngay ở lần gọi `POST /api/recommendations` tiếp theo vì `InMemoryRecommendationSource` đọc trực tiếp từ `AttractionCatalog`.
