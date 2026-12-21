package vn.travelmate.adapter.out.memory;

import java.util.List;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;

public final class InMemoryAttractionCatalog implements AttractionCatalog {
    private static final List<Attraction> SAMPLE_ATTRACTIONS = List.of(
            new Attraction("museum", "Bảo tàng Đà Nẵng", "Văn hóa", 60, 50000),
            new Attraction("market", "Chợ Cồn", "Ẩm thực", 45, 0),
            new Attraction("beach", "Bãi biển Mỹ Khê", "Thiên nhiên", 60, 0)
    );

    @Override
    public List<Attraction> findAll() {
        return SAMPLE_ATTRACTIONS;
    }
}
