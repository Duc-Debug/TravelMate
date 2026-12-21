package vn.travelmate.application.service;

import vn.travelmate.application.exception.ApplicationException;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.ManageTripUseCase;
import vn.travelmate.application.port.in.RenameAttractionUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.domain.model.AccountIdentity;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.SavedTrip;

public final class ResourceAccessService implements ManageTripUseCase, RenameAttractionUseCase {
    private final CurrentSessionUseCase sessions;
    private final SavedTripStore trips;
    private final AttractionCatalog catalog;

    public ResourceAccessService(CurrentSessionUseCase sessions, SavedTripStore trips, AttractionCatalog catalog) {
        this.sessions = sessions;
        this.trips = trips;
        this.catalog = catalog;
    }

    private AccountIdentity identity() {
        return sessions.currentSession().orElseThrow(() ->
                new ApplicationException("SIGN_IN_REQUIRED", "Vui lòng đăng nhập để tiếp tục.")).identity();
    }

    @Override
    public SavedTrip read(long id) {
        return trips.findOwned(identity().email(), id).orElseThrow(ResourceAccessService::notFound);
    }

    @Override
    public SavedTrip rename(long id, String title) {
        var owner = identity().email();
        return trips.renameOwned(owner, id, validName(title)).orElseThrow(ResourceAccessService::notFound);
    }

    @Override
    public Attraction rename(String id, String name) {
        if (!identity().canEditCatalog()) {
            throw new ApplicationException("FORBIDDEN", "Bạn không có quyền sửa danh mục.");
        }
        return catalog.rename(id, validName(name)).orElseThrow(ResourceAccessService::notFound);
    }

    private static String validName(String value) {
        if (value == null || value.isBlank()) {
            throw new ApplicationException("INVALID_INPUT", "Tên không được để trống.");
        }
        return value.strip();
    }

    private static ApplicationException notFound() {
        return new ApplicationException("NOT_FOUND", "Không tìm thấy dữ liệu.");
    }
}
