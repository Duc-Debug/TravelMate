# UML nền tảng TravelMate

Sơ đồ mô tả thiết kế mục tiêu cho US-01 đến US-05 để đối chiếu với [SRS](srs.md). Trong nền tảng TECH-01, lớp `Attraction` và dữ liệu `City`, `Attraction`, `TravelLeg` có phần lưu trữ mẫu đã chạy. `Trip` trong sơ đồ là mô hình mục tiêu cho US-03. Mã hiện tại dùng `SavedTrip` để đọc lịch mẫu.

## Sơ đồ use case

```mermaid
flowchart LR
    Guest[Khách chưa đăng nhập]
    Traveler[Khách du lịch]
    Admin[Quản trị viên]
    subgraph System[TravelMate]
        UC04A([US-04 · Đọc và cập nhật chuyến của mình])
        UC04B([US-04 · Kiểm tra phiên và quyền])
        UC01([US-01 · Quản lý thành phố và điểm tham quan])
        UC02([US-02 · Khai báo giờ mở cửa và chặng])
        UC03([US-03 · Tạo chuyến và lưu yêu cầu])
        UC05([US-05 · Xem gợi ý và chi tiết điểm])
    end
    Traveler --- UC04A
    Traveler --- UC03
    Traveler --- UC05
    Admin --- UC01
    Admin --- UC02
    Guest --- UC04B
    UC04A -.->|include| UC04B
    UC01 -.->|include| UC04B
    UC02 -.->|include| UC04B
    UC03 -.->|include| UC04B
    UC05 -.->|include| UC04B
```

Khách chưa đăng nhập nhận yêu cầu đăng nhập khi vào dữ liệu riêng. Máy chủ dùng phiên để kiểm tra quyền của khách du lịch hoặc quản trị viên trước khi trả dữ liệu riêng hoặc thay đổi dữ liệu.

## Sơ đồ lớp

```mermaid
classDiagram
    class Account {
        +String email
        +Role role
    }
    class Session {
        +Instant expiresAt
    }
    class City {
        +String id
        +String name
        +boolean active
    }
    class Attraction {
        +String id
        +String name
        +String interest
        +int visitMinutes
        +int estimatedCostVnd
        +boolean active
    }
    class OpeningWindow {
        +DayOfWeek day
        +LocalTime opensAt
        +LocalTime closesAt
    }
    class TravelLeg {
        +int travelMinutes
    }
    class DeparturePoint {
        +String id
        +String name
    }
    class Trip {
        +long id
        +LocalDate startsOn
        +LocalDate endsOn
        +long budgetVnd
    }
    class TripDay {
        +LocalDate date
        +LocalTime startsAt
        +LocalTime endsAt
    }
    class InterestWeight {
        +String category
        +int weight
    }
    class RankedAttraction {
        +String matchingInterest
        +int rank
    }
    Account "1" --> "0..*" Trip : US-04 owner
    Account "1" <-- "0..*" Session : US-04 identity
    City "1" --> "0..*" Attraction : US-01 catalog
    Attraction "1" *-- "0..*" OpeningWindow : US-02 opening hours
    TravelLeg "0..*" --> "1" Attraction : US-02 origin
    TravelLeg "0..*" --> "1" Attraction : US-02 destination
    City "1" --> "0..*" DeparturePoint : US-03 configured points
    Trip "0..*" --> "1" City : US-03 destination
    Trip "1" *-- "1..*" TripDay : US-03 day windows
    TripDay "0..*" --> "1" DeparturePoint : US-03 daily start
    Trip "1" *-- "1..*" InterestWeight : US-03 preferences
    Trip "1" --> "0..*" RankedAttraction : US-05 recommendations
    RankedAttraction "0..*" --> "1" Attraction : US-05 catalog details
```

`RankedAttraction` biểu diễn kết quả đọc của US-05. Tên, thời lượng và chi phí lấy từ `Attraction`. Chi tiết giờ mở cửa lấy theo `OpeningWindow`.

## Use case của bản tích hợp Sprint 3

Các sơ đồ nền tảng phía trên mô tả thiết kế ban đầu. Các sơ đồ dưới đây dùng tên lớp và luồng của bản tích hợp sau CR-01.

```mermaid
flowchart LR
    Admin[Quản trị viên] --> Close([Thêm hoặc bỏ ngày nghỉ riêng])
    Owner[Chủ chuyến] --> Create([Nhập và xác nhận yêu cầu])
    Owner --> Plan([Sinh, sửa và chốt lịch])
    Owner --> Open([Mở lại lịch đã lưu])
    Open --> Check([Kiểm tra lượt theo giờ hiệu lực])
    Plan --> Check
    Reviewer[Người đánh giá] --> Compare([So sánh hai thuật toán trên dữ liệu mẫu])
```

## Lớp và quan hệ của CR-01

```mermaid
classDiagram
    ManageScheduleDataUseCase <|.. ManageScheduleDataService
    ScheduleDataStore <|.. SqliteScheduleDataStore
    ManageScheduleDataService --> ScheduleDataStore
    SavedItineraryService --> ScheduleDataStore
    SavedItineraryService --> TripItineraryRules : applyClosures
    SavedItineraryService --> CheckItineraryUseCase
    TripRequirementsService --> TripItineraryRules
    SavedItinerary *-- Rules
    Rules *-- Place
    Place *-- AttractionRules
    class Place {
        +withClosures(dates) Place
    }
    class ScheduleDataStore {
        +closures(attractionId)
        +setClosure(attractionId, date, closed)
    }
```

## Tuần tự khi mở lịch đã xác nhận

```mermaid
sequenceDiagram
    actor A as Quản trị viên
    participant C as ScheduleDataController
    participant M as ManageScheduleDataService
    participant S as SqliteScheduleDataStore
    participant R as React
    participant H as SavedItineraryController
    participant U as SavedItineraryService
    participant T as SavedTripStore
    participant V as CheckItineraryUseCase
    A->>C: PUT /api/attractions/museum/closures
    C->>M: setClosure
    M->>M: Kiểm tra quyền và điểm đang hoạt động
    M->>S: Ghi ngoại lệ ngày 02/06
    R->>H: GET /api/trips/{id}/itinerary
    H->>U: open
    U->>T: Tìm lịch theo chủ chuyến và mã chuyến
    U->>S: Đọc ngày đóng cửa của từng điểm
    U-->>H: Lịch gốc và khung giờ hiệu lực
    H-->>R: plan, revision, status và dữ liệu xếp lịch
    R->>H: POST /api/trips/{id}/itinerary/check
    H->>U: check
    U->>V: Kiểm tra lại giờ hiệu lực và kế hoạch
    V-->>U: OPENING_HOURS
    U-->>H: Danh sách vi phạm
    H-->>R: Cảnh báo theo lượt
```

## Thành phần

```mermaid
flowchart LR
    Web[React và Vite] --> HTTP[Spring MVC]
    Eval[Node BL và TM] --> HTTP
    HTTP --> Use[Application use cases]
    Use --> Domain[Domain models và policies]
    Use --> Ports[Output ports]
    SQLiteAdapter[SQLite adapters] -. triển khai .-> Ports
    SQLiteAdapter --> DB[(SQLite)]
    AIAdapter[AI adapter] -. triển khai .-> Ports
    AIAdapter --> AI[Dịch vụ AI tùy cấu hình]
```
