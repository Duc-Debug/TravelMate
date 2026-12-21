# Ocean Glass • Quy ước giao diện TravelMate
Phạm vi là web React phục vụ lập lịch du lịch tại một thành phố mẫu. Ưu tiên lịch rõ ràng, dễ sửa và phân biệt được bản nháp với bản đã chốt. Giao diện tiếng Việt, tên mã nguồn tiếng Anh. Xem [QA](QA.md) trước khi tạo PR.

## Nguồn chuẩn
- Issue và backlog V2 quy định nghiệp vụ. Phân biệt ID story với số issue. Ghi các AC, BR áp dụng trong issue để Agent đọc được khi thiếu Excel. Nếu có xung đột, nêu rõ trước khi sửa hành vi.
- frontend/src/styles/ocean.css quy định giá trị màu, khoảng cách, bán kính, bóng, font và gradient. Sửa giá trị tại đó. Các CSS Module chỉ dùng biến cho các thuộc tính đã có token.
- frontend/src/components/ui/OceanDock là điểm tích hợp duy nhất với rdev/liquid-glass-react. Mẫu đã có dock, token và trang thử. Các component và màn hình còn lại bên dưới là kế hoạch triển khai.
- AGENTS.md dẫn tới skill. Với công cụ không tự đọc .agent, chỉ rõ đường dẫn SKILL.md trong prompt. Khi dùng Copilot có thể thêm cùng đường dẫn vào .github/copilot-instructions.md và yêu cầu đọc trực tiếp. Không nhân bản toàn bộ đặc tả ở nhiều nơi.

## Màu sắc và chất liệu
Ưu tiên nền Cloud White, thẻ trắng, chữ Ink, mô tả Secondary. Dùng Ocean Blue cho hành động chính, Deep Ocean cho hover và chữ trên nền sáng. Turquoise và Sunset dùng trang trí. Gradient AI dùng cho viền, giữ chữ trên nền đặc. Trạng thái dùng màu kèm biểu tượng hoặc chữ. Không phụ thuộc ảnh để tạo tương phản.

Phân bổ tham khảo 70% nội dung thường, 20% kính, 10% điểm nhấn. Chỉ bật liquid cho một thanh nổi khi có ảnh hoặc họa tiết phía sau. CSS blur phù hợp với tìm kiếm, toolbar và nút trên ảnh. Không dùng kính cho bảng quản trị, trường nhập, cảnh báo, số tiền và timeline. Nếu cần GlassSurface tổng quát, tạo CSS Module dùng --tm-glass, --tm-edge, --tm-shadow và --tm-blur với nền trắng dự phòng. Không dùng nav làm vỏ card.

| Mode OceanDock | Cách dùng |
|---|---|
| css mặc định | Kính mờ, không render SVG filter |
| liquid | Thêm khúc xạ. Dùng kiểu standard, bo 32px, cao 64px. Kiểm tra cả khi không thấy khúc xạ |
| solid | Trắng đặc, thích hợp thiết bị chậm hoặc nền phức tạp |

Giảm chuyển động chuyển liquid về css. Forced colors, giảm độ trong suốt hoặc thiếu backdrop-filter chuyển về solid. Hỗ trợ blur không chứng minh hỗ trợ displacement. Khi cần loại hẳn mã thư viện khỏi bundle, thay import tĩnh bằng lazy import có fallback hoặc xóa lớp trang trí và import trước khi gỡ package.

## Typography và kích thước
Be Vietnam Pro 400/600/700. Hero 48/32px, H1 36/28px, H2 28/24px, H3 22/20px theo desktop/mobile. Tiêu đề card 18px, body 16px, nút 15px, chú thích 14px, badge 12px. Body line-height 1.5–1.6. Ưu tiên rem trong ứng dụng. Dùng thang 4, 8, 12, 16, 24, 32, 48, 64px. Card bo 24px, trường 14px, dropdown 16px, modal 28px, sheet 32px. Focus viền 3px cách 2px. Chuyển trạng thái 150–220ms, bỏ chuyển động không thiết yếu khi reduced motion.

## Hợp đồng component cần tạo
| Component | Quy ước |
|---|---|
| Button | variant primary, secondary, glass, outline, ghost, destructive, ai, icon. size sm/md/lg cao 36/44/52px, padding ngang 16/20/24px. Vùng chạm ít nhất 44px. Mặc định type=button. Khi loading khóa gửi lặp, aria-busy, giữ nhãn. Icon đơn có tên truy cập |
| Input, Select | Nhãn luôn hiện, liên kết lỗi qua aria-describedby, nhập sai giữ dữ liệu. Ngân sách bằng VND, trọng số nguyên 1–5 |
| Dialog, Tabs, Sheet | Bàn phím, Escape, khôi phục focus. Chuyển ngày không làm mất lịch nháp |
| DestinationCard | Ảnh 16:10 nếu có, tên, nhóm, phút, phí, khung giờ nếu API cung cấp. Không suy đoán giờ mở cửa |
| ItineraryTimeline | Tách lượt và chặng có hướng. Phút đi tính cả từ nơi xuất phát mỗi ngày. Cho phép đổi thứ tự bằng nút ngay cả khi hỗ trợ kéo thả |
| ViolationAlert, BudgetSummary | Nêu lỗi ngay cạnh lượt và tổng hợp theo ngày, toàn chuyến. Hiển thị rõ chỉ tính phí tham quan |
| LoadingState, EmptyState, ErrorState | Nêu tình trạng và bước tiếp theo. Lỗi tải có thử lại. Lỗi nghiệp vụ phải còn hiển thị sau khi toast biến mất |

## Phân chia mã và dependency
Giữ frontend/src/app cho router, provider khi cần. layouts chứa MainLayout, AuthLayout, AdminLayout. components/ui dùng chung, components/layout cho header, sidebar, components/feedback cho trạng thái. Mỗi features/{auth,attractions,trips,itinerary,ai-prefill,admin} tạo api, components, pages, hooks, schemas, utils, tests theo nhu cầu. Dùng services/httpClient.js cho quy ước HTTP chung. Tách logic lọc trong App.jsx dần theo story.

Giữ backend/src/main/java/vn/travelmate/{domain,application,adapter}. Domain giữ thuật toán và ràng buộc, application giữ use case và port, adapter giữ HTTP, AI, persistence, config. Dùng chung validator cho baseline và TravelMate. API kiểm tra chủ chuyến và vai trò kể cả khi UI ẩn nút.

Chỉ cài khi có nhu cầu thực tế. Đọc README và kiểm tra peer dependencies trước khi chọn phiên bản.
- [Radix](https://github.com/radix-ui/primitives) cho dialog, tabs. [Lucide](https://github.com/lucide-icons/lucide) cho icon. [Motion](https://github.com/motiondivision/motion) cho animation phức tạp.
- [React Hook Form](https://github.com/react-hook-form/react-hook-form) và [Zod](https://github.com/colinhacks/zod) cho form. [React Router](https://github.com/remix-run/react-router) cho route. [TanStack Query](https://github.com/TanStack/query) cho cache và retry.
- [Sonner](https://github.com/emilkowalski/sonner) cho toast, [date-fns](https://github.com/date-fns/date-fns) cho ngày. [dnd-kit](https://github.com/clauderic/dnd-kit) và [Vaul](https://github.com/emilkowalski/vaul) tùy chọn. Vitest và React Testing Library khi nhóm thiết lập test.
- [shadcn/ui](https://github.com/shadcn-ui/ui), [Magic UI](https://github.com/magicuidesign/magicui), [React Bits](https://github.com/DavidHDev/react-bits), [Aceternity](https://ui.aceternity.com/) và [nkzw-tech](https://github.com/nkzw-tech/liquid-glass) chỉ tham khảo. Không cài hai engine kính hoặc chuyển stack chỉ để lấy một hiệu ứng.

## Luồng theo Sprint
1. Tuần 1 làm nền UI, login, logout, duy trì phiên và phân quyền (US-22/23/24/04). Admin có sidebar riêng quản lý điểm, khung giờ và chặng (01/02). Khách tạo chuyến qua ba bước ngày và nơi xuất phát, sở thích có trọng số, giờ mỗi ngày và ngân sách (03). Xem gợi ý xếp hạng và chi tiết theo yêu cầu (05), kiểm tra lịch mẫu (06). Danh mục trước khi tạo chuyến chỉ là khám phá.
2. Tuần 2 thêm AI tiếng Việt điền trước, duyệt từng trường trước khi lưu (13). Sinh, sửa, tổng hợp và chốt lịch (07/08/09/10). Chỉ chốt khi có lượt và không có lỗi. Mở lại ở Chuyến đi của tôi (18). Sửa yêu cầu hoặc lịch đã chốt chuyển về nháp (29). Khi tạo lại giữ bản cũ đến khi có phương án hợp lệ và chủ chuyến đồng ý thay (31).
3. Tuần 3 kiểm tra ngày đóng cửa ngoại lệ CR-01 và ngày bình thường, hồi quy, đo hiệu năng và xuất báo cáo 20 cặp cùng dữ liệu, cấu hình, validator (US-11). Báo cáo ngoài menu khách. Chưa đưa đăng ký, xóa chuyến, khóa lượt, gợi ý sửa, in PDF hoặc bản đồ tương tác vào MVP.

Desktop dùng header nổi với logo, Khám phá, Chuyến đi, Tạo chuyến và tài khoản. Planner rộng chia 25/50/25 cho gợi ý, lịch và tổng kết. Mobile một cột, chọn ngày phía trên, gợi ý trong sheet và tổng phí kèm CTA cuối màn hình. Tránh chồng dock với CTA. Khi có đủ route có thể mở rộng navigation thành Khám phá, Tạo, Chuyến đi, Tài khoản.
