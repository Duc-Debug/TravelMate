package vn.travelmate.adapter.out.memory;

import java.util.List;
import java.util.Map;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.application.port.out.RecommendationAttractionSource;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.AttractionDetail;

public final class InMemoryRecommendationSource implements RecommendationAttractionSource {
    private static final AttractionMetadata DEFAULT_METADATA = new AttractionMetadata(
            "Điểm tham quan nổi bật trong danh mục Đà Nẵng.",
            "Đà Nẵng",
            "08:00–17:00",
            true
    );

    private static final Map<String, AttractionMetadata> METADATA_BY_ID = Map.of(
            "museum", new AttractionMetadata(
                    "Giới thiệu lịch sử hình thành, đời sống và kiến trúc đặc trưng của thành phố Đà Nẵng.",
                    "Đà Nẵng",
                    "08:00–17:00",
                    true
            ),
            "market", new AttractionMetadata(
                    "Thiên đường ẩm thực địa phương với mì Quảng, bánh xèo, chè và đặc sản miền Trung.",
                    "Đà Nẵng",
                    "07:00–19:30",
                    true
            ),
            "beach", new AttractionMetadata(
                    "Bãi biển cát trắng dài, thích hợp tắm biển, dạo bộ và thể thao ngoài trời buổi sáng.",
                    "Đà Nẵng",
                    "05:00–20:00",
                    true
            )
    );

    private final AttractionCatalog catalog;

    public InMemoryRecommendationSource(AttractionCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<AttractionDetail> findAll() {
        return catalog.findAll().stream()
                .map(InMemoryRecommendationSource::toDetail)
                .toList();
    }

    private static AttractionDetail toDetail(Attraction attraction) {
        var metadata = METADATA_BY_ID.getOrDefault(attraction.id(), DEFAULT_METADATA);
        return new AttractionDetail(
                attraction.id(),
                attraction.name(),
                metadata.description(),
                metadata.city(),
                List.of(attraction.interest()),
                metadata.openingHours(),
                attraction.visitMinutes(),
                attraction.estimatedCostVnd(),
                metadata.active()
        );
    }

    private record AttractionMetadata(
            String description,
            String city,
            String openingHours,
            boolean active
    ) {
    }
}
