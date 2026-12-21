package vn.travelmate.adapter.out.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;

public final class InMemoryAttractionCatalog implements AttractionCatalog {
    private volatile List<Attraction> attractions = List.of(
            new Attraction("museum", "Bảo tàng Đà Nẵng", "Văn hóa", 60, 50000),
            new Attraction("market", "Chợ Cồn", "Ẩm thực", 45, 0),
            new Attraction("beach", "Bãi biển Mỹ Khê", "Thiên nhiên", 60, 0)
    );

    @Override
    public List<Attraction> findAll() {
        return attractions;
    }

    @Override
    public synchronized Optional<Attraction> rename(String id, String name) {
        var updated = new ArrayList<>(attractions);
        for (int index = 0; index < updated.size(); index++) {
            var item = updated.get(index);
            if (item.id().equals(id)) {
                var renamed = new Attraction(id, name, item.interest(), item.visitMinutes(), item.estimatedCostVnd());
                updated.set(index, renamed);
                attractions = List.copyOf(updated);
                return Optional.of(renamed);
            }
        }
        return Optional.empty();
    }
}
