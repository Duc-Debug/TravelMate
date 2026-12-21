package vn.travelmate.adapter.out.memory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;

public final class InMemoryAttractionCatalog implements AttractionCatalog {
    private static final List<Attraction> SAMPLE_ATTRACTIONS = List.of(
            new Attraction("museum", "Bảo tàng Đà Nẵng", "Văn hóa", 60, 50000),
            new Attraction("market", "Chợ Cồn", "Ẩm thực", 45, 0),
            new Attraction("beach", "Bãi biển Mỹ Khê", "Thiên nhiên", 60, 0)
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
