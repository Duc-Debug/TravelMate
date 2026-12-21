package vn.travelmate.adapter.out.memory;

import java.util.List;
import vn.travelmate.application.port.out.RecommendationAttractionSource;
import vn.travelmate.domain.model.AttractionDetail;

public final class InMemoryRecommendationSource implements RecommendationAttractionSource {
    private static final List<AttractionDetail> SAMPLE_ATTRACTIONS = List.of(
            new AttractionDetail(
                    "dn-cham-museum",
                    "Bảo tàng Điêu khắc Chăm",
                    "Trưng bày bộ sưu tập điêu khắc Chăm lớn nhất thế giới ngay bên bờ sông Hàn.",
                    "Đà Nẵng",
                    List.of("Văn hóa"),
                    "07:00–17:00",
                    60,
                    50000,
                    true
            ),
            new AttractionDetail(
                    "dn-my-khe",
                    "Bãi biển Mỹ Khê (khu dịch vụ)",
                    "Bãi biển cát trắng dài, thích hợp tắm biển, dạo bộ và thể thao ngoài trời buổi sáng.",
                    "Đà Nẵng",
                    List.of("Biển"),
                    "05:00–20:00",
                    90,
                    50000,
                    true
            ),
            new AttractionDetail(
                    "dn-danang-museum",
                    "Bảo tàng Đà Nẵng",
                    "Giới thiệu lịch sử hình thành, đời sống và kiến trúc đặc trưng của thành phố Đà Nẵng.",
                    "Đà Nẵng",
                    List.of("Văn hóa"),
                    "08:00–17:00",
                    60,
                    20000,
                    true
            ),
            new AttractionDetail(
                    "dn-marble-mountains",
                    "Danh thắng Ngũ Hành Sơn",
                    "Quần thể núi đá vôi, hang động và chùa cổ nổi tiếng phía nam thành phố.",
                    "Đà Nẵng",
                    List.of("Văn hóa", "Thiên nhiên"),
                    "07:00–17:30",
                    90,
                    40000,
                    true
            ),
            new AttractionDetail(
                    "dn-non-nuoc-beach",
                    "Bãi biển Non Nước",
                    "Bờ biển yên tĩnh dưới chân Ngũ Hành Sơn, thích hợp ngắm bình minh và nghỉ ngơi.",
                    "Đà Nẵng",
                    List.of("Biển", "Thiên nhiên"),
                    "05:30–18:30",
                    60,
                    0,
                    true
            ),
            new AttractionDetail(
                    "dn-con-market",
                    "Chợ Cồn",
                    "Thiên đường ẩm thực địa phương với mì Quảng, bánh xèo, chè và đặc sản miền Trung.",
                    "Đà Nẵng",
                    List.of("Ẩm thực"),
                    "07:00–19:30",
                    45,
                    0,
                    true
            ),
            new AttractionDetail(
                    "dn-son-tra-peninsula",
                    "Bán đảo Sơn Trà",
                    "Cung đường ven biển xanh mát kết hợp ngắm toàn cảnh Đà Nẵng từ trên cao.",
                    "Đà Nẵng",
                    List.of("Thiên nhiên", "Biển"),
                    "06:00–18:00",
                    90,
                    40000,
                    true
            ),
            new AttractionDetail(
                    "dn-closed-gallery",
                    "Không gian triển lãm cũ",
                    "Điểm trưng bày tạm ngừng hoạt động để kiểm tra loại trừ dữ liệu ngừng sử dụng.",
                    "Đà Nẵng",
                    List.of("Văn hóa"),
                    "08:00–17:00",
                    45,
                    0,
                    false
            )
    );

    @Override
    public List<AttractionDetail> findAll() {
        return SAMPLE_ATTRACTIONS;
    }
}
