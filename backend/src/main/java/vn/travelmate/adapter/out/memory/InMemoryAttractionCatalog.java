package vn.travelmate.adapter.out.memory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.Interest;

public final class InMemoryAttractionCatalog implements AttractionCatalog {
    public static final List<Interest> INTERESTS = List.of(
            new Interest("culture", "Văn hóa"),
            new Interest("beach", "Biển"),
            new Interest("nature", "Thiên nhiên"),
            new Interest("food", "Ẩm thực")
    );
    public static final Attraction MUSEUM =
            new Attraction("museum", "Bảo tàng Điêu khắc Chăm", INTERESTS.get(0), 60, 50000, "danang");
    private static final List<Attraction> SAMPLE_ATTRACTIONS = List.of(
            MUSEUM,
            new Attraction("market", "Chợ Cồn", INTERESTS.get(3), 45, 0, "danang"),
            new Attraction("beach", "Bãi biển Mỹ Khê", INTERESTS.get(2), 60, 0, "danang")
    );

    private final Map<String, Attraction> attractions = new LinkedHashMap<>();

    public InMemoryAttractionCatalog() {
        SAMPLE_ATTRACTIONS.forEach(attraction -> attractions.put(attraction.id(), attraction));
    }

    @Override
    public synchronized List<Attraction> findAll() {
        return List.copyOf(attractions.values());
    }

    @Override
    public synchronized boolean replace(Attraction attraction) {
        return attractions.replace(attraction.id(), attraction) != null;
    }
}
