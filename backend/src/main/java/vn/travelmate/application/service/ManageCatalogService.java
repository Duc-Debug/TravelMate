package vn.travelmate.application.service;

import java.util.List;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.Interest;
import vn.travelmate.domain.model.City;
import java.util.UUID;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.application.exception.ApplicationException;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.ManageCatalogUseCase;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.domain.model.AccountIdentity.Role;

public record ManageCatalogService(CatalogStore store, CurrentSessionUseCase sessions) implements ManageCatalogUseCase {
    private void requireAdmin() {
        var session = sessions.currentSession().orElseThrow(() ->
                new ApplicationException("SIGN_IN_REQUIRED", "Vui lòng đăng nhập để tiếp tục."));
        if (session.identity().role() != Role.ADMINISTRATOR) {
            throw new ApplicationException("FORBIDDEN", "Chỉ quản trị viên được cập nhật danh mục.");
        }
    }

    private ApplicationException missing() {
        return new ApplicationException("NOT_FOUND", "Không tìm thấy mục đang hoạt động.");
    }

    @Override
    public List<Interest> interests() {
        return store.interests();
    }

    @Override
    public List<City> cities() {
        return store.cities();
    }

    @Override
    public City saveCity(String id, String name) {
        requireAdmin();
        var city = new City(id == null ? UUID.randomUUID().toString() : id, name);
        if (!store.saveCity(city, id == null)) throw missing();
        return city;
    }

    @Override
    public Attraction saveAttraction(String id, String cityId, String name, String interestId, int minutes, int fee) {
        requireAdmin();
        if (id != null && cityId == null) {
            cityId = store.findAll().stream().filter(a -> a.id().equals(id))
                    .map(Attraction::cityId).findFirst().orElseThrow(this::missing);
        }
        var interest = store.interests().stream().filter(item -> item.id().equals(interestId))
                .findFirst().orElseThrow(() -> new DomainException(
                        "INVALID_ATTRACTION_INTEREST", "Hãy chọn nhóm sở thích có trong danh sách."));
        var attraction = new Attraction(id == null ? UUID.randomUUID().toString() : id,
                name, interest, minutes, fee, cityId);
        if (!store.saveAttraction(attraction, id == null)) throw missing();
        return attraction;
    }

    @Override
    public void deactivateCity(String id) {
        requireAdmin();
        if (!store.deactivateCity(id)) throw missing();
    }

    @Override
    public void deactivateAttraction(String id) {
        requireAdmin();
        if (!store.deactivateAttraction(id)) throw missing();
    }
}
