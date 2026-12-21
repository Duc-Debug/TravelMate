package vn.travelmate.application.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import vn.travelmate.application.exception.AccessException;
import vn.travelmate.application.exception.AccessException.Reason;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.domain.exception.InvalidTripRequirements;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.TripPlanningOptions;
import vn.travelmate.domain.model.TripRequirements;

public final class TripRequirementsService implements TripRequirementsUseCase {
    private final CurrentSessionUseCase sessions;
    private final TripPlanningCatalog catalog;
    private final TripRequirementsStore store;

    public TripRequirementsService(CurrentSessionUseCase sessions, TripPlanningCatalog catalog,
                                   TripRequirementsStore store) {
        this.sessions = sessions;
        this.catalog = catalog;
        this.store = store;
    }

    @Override
    public TripPlanningOptions options() {
        travelerEmail();
        return catalog.options();
    }

    @Override
    public long create(TripRequirements requirements) {
        String owner = travelerEmail();
        validateCatalogSelections(requirements, catalog.options());
        return store.create(owner, requirements).orElseThrow(TripRequirementsService::inactiveCity);
    }

    @Override
    public List<Summary> list() {
        return store.findAllOwnedBy(travelerEmail());
    }

    @Override
    public SavedTripRequirements get(long id) {
        return store.findOwnedBy(travelerEmail(), id).orElseThrow(() -> new AccessException(Reason.NOT_FOUND));
    }

    private String travelerEmail() {
        var session = sessions.currentSession().orElseThrow(() -> new AccessException(Reason.SIGN_IN_REQUIRED));
        if (session.identity().role() != Role.TRAVELER) {
            throw new AccessException(Reason.FORBIDDEN);
        }
        return session.identity().email();
    }

    private static void validateCatalogSelections(TripRequirements requirements, TripPlanningOptions options) {
        var city = options.cities().stream().filter(item -> item.id().equals(requirements.cityId()))
                .findFirst().orElseThrow(TripRequirementsService::inactiveCity);
        var pointIds = city.departurePoints().stream().map(TripPlanningOptions.Selection::id).collect(Collectors.toSet());
        var interestIds = options.interests().stream().map(TripPlanningOptions.Selection::id).collect(Collectors.toSet());
        var fields = new HashMap<String, String>();
        for (int index = 0; index < requirements.days().size(); index++) {
            if (!pointIds.contains(requirements.days().get(index).departurePointId())) {
                fields.put("days[" + index + "].departurePointId", "Chọn điểm xuất phát thuộc thành phố này.");
            }
        }
        for (String id : requirements.interests().keySet()) {
            if (!interestIds.contains(id)) {
                fields.put("interests", "Chọn nhóm sở thích trong danh sách.");
            }
        }
        if (!fields.isEmpty()) {
            throw new InvalidTripRequirements(fields);
        }
    }

    private static InvalidTripRequirements inactiveCity() {
        return new InvalidTripRequirements(Map.of("cityId", "Chọn điểm đến đang hoạt động."));
    }
}
