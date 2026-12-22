package vn.travelmate.application.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import vn.travelmate.application.exception.AccessException.Reason;
import vn.travelmate.application.exception.AccessException;
import vn.travelmate.application.exception.ApplicationException;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.application.port.out.ScheduleDataStore;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.domain.exception.InvalidTripRequirements;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.SavedItinerary;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.TripPlanningOptions;
import vn.travelmate.domain.model.TripRequirements;

public final class TripRequirementsService implements TripRequirementsUseCase {
    private final CurrentSessionUseCase sessions;
    private final TripPlanningCatalog catalog;
    private final TripRequirementsStore store;
    private final SavedTripStore drafts;
    private final CheckItineraryUseCase checker;
    private final TripItineraryRules itineraryRules;

    public TripRequirementsService(CurrentSessionUseCase sessions, TripPlanningCatalog catalog,
                                   TripRequirementsStore store, SavedTripStore drafts, CheckItineraryUseCase checker,
                                   CatalogStore attractions, ScheduleDataStore schedule) {
        this.sessions = sessions;
        this.catalog = catalog;
        this.store = store;
        this.drafts = drafts;
        this.checker = checker;
        this.itineraryRules = new TripItineraryRules(attractions, schedule);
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
        return store.create(owner, requirements, itineraryRules.build(requirements, List.of()))
                .orElseThrow(TripRequirementsService::inactiveCity);
    }

    @Override
    public List<Summary> list() {
        return store.findAllOwnedBy(travelerEmail());
    }

    @Override
    public SavedTripRequirements get(long id) {
        return store.findOwnedBy(travelerEmail(), id).orElseThrow(() -> new AccessException(Reason.NOT_FOUND));
    }

    @Override
    public UpdateResult update(long id, Long revision, TripRequirements requirements, boolean allowVisitRemoval) {
        String owner = travelerEmail();
        var current = store.findOwnedBy(owner, id).orElseThrow(() -> new AccessException(Reason.NOT_FOUND));
        if (!current.requirements().cityId().equals(requirements.cityId())) {
            throw new InvalidTripRequirements(Map.of("cityId", "Điểm đến không thể thay đổi khi sửa yêu cầu chuyến."));
        }
        if (!java.util.Objects.equals(revision, current.itineraryRevision())) throw stale();
        validateCatalogSelections(requirements, catalog.options());
        var draft = current.itineraryId() == null ? null : drafts.findItinerary(owner, current.itineraryId())
                .orElseThrow(TripRequirementsService::stale);
        if (draft != null && !java.util.Objects.equals(revision, draft.revision())) throw stale();
        if (draft != null && current.requirements().equals(requirements)) {
            return new UpdateResult(current, checker.check(itineraryRules.effective(draft.rules()).forPlan(draft.plan())));
        }
        var rules = itineraryRules.build(requirements, draft == null ? List.of() : draft.rules().attractions());
        var oldPlan = draft == null ? List.<PlanDay>of() : draft.plan();
        var kept = oldPlan.stream().filter(day -> rules.days().containsKey(day.date())).toList();
        int removed = oldPlan.stream().filter(day -> !rules.days().containsKey(day.date()))
                .mapToInt(day -> day.visits().size()).sum();
        if (removed > 0 && !allowVisitRemoval) {
            throw new ApplicationException("VISITS_WOULD_BE_REMOVED",
                    "Thay đổi ngày sẽ xóa " + removed + " lượt tham quan. Bạn có muốn tiếp tục?");
        }
        var violations = checker.check(itineraryRules.effective(rules).forPlan(kept));
        if (!store.update(owner, current, requirements, rules, kept, SavedItineraryService.summarize(rules, kept))) {
            throw stale();
        }
        return new UpdateResult(store.findOwnedBy(owner, id).orElseThrow(() -> new AccessException(Reason.NOT_FOUND)),
                violations);
    }

    private static ApplicationException stale() {
        return new ApplicationException("STALE_ITINERARY", "Chuyến đi đã thay đổi. Mở lại chuyến trước khi sửa.");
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
