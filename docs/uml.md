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
