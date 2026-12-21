package vn.travelmate.adapter.out.memory;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.RecommendationAttractionSource;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.AttractionDetail;
import vn.travelmate.domain.model.City;

public final class InMemoryRecommendationSource implements RecommendationAttractionSource {
    private static final AttractionMetadata DEFAULT_METADATA = new AttractionMetadata(
            "Điểm tham quan nổi bật trong danh mục.",
            "08:00–17:00"
    );

    private static final Map<String, AttractionMetadata> METADATA_BY_ID = Map.of(
            "museum", new AttractionMetadata(
                    "Giới thiệu lịch sử hình thành, đời sống và kiến trúc đặc trưng của thành phố Đà Nẵng.",
                    "08:00–17:00"
            ),
            "market", new AttractionMetadata(
                    "Thiên đường ẩm thực địa phương với mì Quảng, bánh xèo, chè và đặc sản miền Trung.",
                    "07:00–19:30"
            ),
            "beach", new AttractionMetadata(
                    "Bãi biển cát trắng dài, thích hợp tắm biển, dạo bộ và thể thao ngoài trời buổi sáng.",
                    "05:00–20:00"
            )
    );

    private final CatalogStore catalog;

    public InMemoryRecommendationSource(CatalogStore catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<AttractionDetail> findAll() {
        var cityNamesById = catalog.cities().stream()
                .collect(Collectors.toMap(City::id, City::name, (first, second) -> first));
        return catalog.findAll().stream()
                .map(attraction -> toDetail(attraction, cityNamesById))
                .toList();
    }

    private static AttractionDetail toDetail(Attraction attraction, Map<String, String> cityNamesById) {
        var metadata = METADATA_BY_ID.getOrDefault(attraction.id(), DEFAULT_METADATA);
        var cityName = cityNamesById.getOrDefault(attraction.cityId(), attraction.cityId());
        return new AttractionDetail(
                attraction.id(),
                attraction.name(),
                metadata.description(),
                cityName,
                List.of(attraction.interest().name()),
                metadata.openingHours(),
                attraction.visitMinutes(),
                attraction.estimatedCostVnd(),
                true
        );
    }

    private record AttractionMetadata(
            String description,
            String openingHours
    ) {
    }
}
