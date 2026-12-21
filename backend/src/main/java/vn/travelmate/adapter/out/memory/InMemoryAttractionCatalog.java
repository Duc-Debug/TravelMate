package vn.travelmate.adapter.out.memory;

import java.util.List;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;

public final class InMemoryAttractionCatalog implements AttractionCatalog {
    public static final Attraction MUSEUM =
            new Attraction("museum", "Bảo tàng Điêu khắc Chăm", "Văn hóa", 60, 50000, "danang");
    private static final List<Attraction> SAMPLE_ATTRACTIONS = List.of(
            MUSEUM,
            new Attraction("market", "Chợ Cồn", "Ẩm thực", 45, 0, "danang"),
            new Attraction("beach", "Bãi biển Mỹ Khê", "Thiên nhiên", 60, 0, "danang")
    );

    @Override
    public List<Attraction> findAll() {
        return SAMPLE_ATTRACTIONS;
    }
}
