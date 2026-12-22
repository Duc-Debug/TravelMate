package vn.travelmate.application.service;

import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import vn.travelmate.application.exception.ApplicationException;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.application.port.in.RankAttractionsUseCase;
import vn.travelmate.application.port.in.SavedItineraryUseCase;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.application.port.out.TripPlanningCatalog;
import vn.travelmate.application.port.out.TripRequirementsStore;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.domain.model.GeneratedItinerary;
import vn.travelmate.domain.model.InterestPreference;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.RecommendationRequest;
import vn.travelmate.domain.model.SavedItinerary;
import vn.travelmate.domain.model.SavedItinerary.Place;

public final class SavedItineraryService implements SavedItineraryUseCase {
    private final CurrentSessionUseCase sessions;
    private final SavedTripStore trips;
    private final CheckItineraryUseCase checker;
    private final GenerateItineraryUseCase generator;
    private final RankAttractionsUseCase ranking;
    private final TripRequirementsStore requirements;
    private final TripPlanningCatalog catalog;

    public SavedItineraryService(CurrentSessionUseCase sessions, SavedTripStore trips, CheckItineraryUseCase checker,
                                 GenerateItineraryUseCase generator, RankAttractionsUseCase ranking,
                                 TripRequirementsStore requirements, TripPlanningCatalog catalog) {
        this.sessions = sessions;
        this.trips = trips;
        this.checker = checker;
        this.generator = generator;
        this.ranking = ranking;
        this.requirements = requirements;
        this.catalog = catalog;
    }

    @Override
    public SavedItinerary open(long tripId) {
        return load(traveler(), tripId);
    }

    @Override
    public Result check(long tripId, long revision, List<PlanDay> plan) {
        var trip = load(traveler(), tripId);
        var input = prepare(trip, revision, plan);
        return new Result(revision, trip.status(), checker.check(input));
    }

    @Override
    public Result save(long tripId, long revision, List<PlanDay> plan) {
        return persist(tripId, revision, plan, false);
    }

    @Override
    public GeneratedItinerary preview(long tripId, long revision) {
        String email = traveler();
        var trip = load(email, tripId);
        if (revision != trip.revision()) throw staleRevision();
        var ranked = rankedAttractions(email, trip);
        return generator.generate(trip.rules().forPlan(List.of()), ranked);
    }

    private List<String> rankedAttractions(String email, SavedItinerary trip) {
        var linked = requirements.findByItinerary(email, trip.tripId());
        if (linked.isEmpty()) {
            return trip.rules().attractions().stream().filter(place -> place.rules().active()).map(Place::id).toList();
        }
        var saved = linked.get();
        if (saved.itineraryRevision() != trip.revision()) throw staleRevision();
        var weights = saved.requirements().interests();
        var preferences = catalog.options().interests().stream()
                .filter(interest -> weights.containsKey(interest.id()))
                .map(interest -> new InterestPreference(interest.name(), weights.get(interest.id())))
                .toList();
        int budget = (int) Math.min(Integer.MAX_VALUE, trip.rules().budgetVnd());
        var allowed = trip.rules().attractions().stream().map(Place::id).collect(Collectors.toSet());
        return ranking.rank(new RecommendationRequest(saved.cityName(), budget, preferences)).items().stream()
                .map(item -> item.attraction().id()).filter(allowed::contains).toList();
    }

    @Override
    public Result replace(long tripId, long revision, List<PlanDay> plan) {
        return persist(tripId, revision, plan, true);
    }

    private Result persist(long tripId, long revision, List<PlanDay> plan, boolean requireFeasible) {
        String email = traveler();
        var trip = load(email, tripId);
        var input = prepare(trip, revision, plan);
        var violations = checker.check(input);
        if (requireFeasible) requireFeasiblePlan(input.plan(), violations.isEmpty());
        if (!trips.updateItinerary(email, tripId, revision, input.plan(), summarize(trip.rules(), input.plan()))) {
            throw staleRevision();
        }
        return new Result(revision + 1, SavedItinerary.Status.DRAFT, violations);
    }

    @Override
    public Result confirm(long tripId, long revision) {
        String email = traveler();
        var trip = load(email, tripId);
        if (revision != trip.revision()) throw staleRevision();
        var violations = checker.check(trip.rules().forPlan(trip.plan()));
        requireFeasiblePlan(trip.plan(), violations.isEmpty());
        if (!trips.confirmItinerary(email, tripId, revision)) {
            throw staleRevision();
        }
        return new Result(revision + 1, SavedItinerary.Status.CONFIRMED, List.of());
    }

    private static void requireFeasiblePlan(List<PlanDay> plan, boolean noViolations) {
        if (plan.stream().allMatch(day -> day.visits().isEmpty())) {
            throw new DomainException("EMPTY_ITINERARY", "Không thể xác nhận lịch trình rỗng.");
        }
        if (!noViolations) {
            throw new DomainException("ITINERARY_HAS_VIOLATIONS", "Không thể xác nhận lịch trình còn vi phạm.");
        }
    }

    private String traveler() {
        var identity = sessions.currentSession()
                .orElseThrow(() -> new ApplicationException("SIGN_IN_REQUIRED", "Vui lòng đăng nhập để tiếp tục."))
                .identity();
        if (identity.role() != Role.TRAVELER) throw missingTrip();
        return identity.email();
    }

    private SavedItinerary load(String email, long tripId) {
        return trips.findItinerary(email, tripId).orElseThrow(this::missingTrip);
    }

    private ItineraryCheck prepare(SavedItinerary trip, long revision, List<PlanDay> plan) {
        if (revision != trip.revision()) throw staleRevision();
        var sorted = plan.stream().sorted(Comparator.comparing(PlanDay::date)).toList();
        var input = trip.rules().forPlan(sorted);
        var dates = new HashSet<>(input.days().keySet());
        for (var day : sorted) {
            if (!dates.remove(day.date()) || day.visits().stream().anyMatch(visit ->
                    visit.start() == null || !input.attractions().containsKey(visit.attractionId()))) {
                throw new DomainException("INVALID_INPUT", "Lượt tham quan hoặc ngày không thuộc chuyến đi.");
            }
        }
        return input;
    }

    static String summarize(SavedItinerary.Rules rules, List<PlanDay> plan) {
        var places = rules.attractions().stream().collect(Collectors.toMap(Place::id, place -> place));
        var summary = plan.stream().flatMap(day -> day.visits().stream().map(visit -> {
            var place = places.get(visit.attractionId());
            return LocalTime.ofSecondOfDay(visit.start() * 60L) + " · " + place.name() + " · "
                    + place.rules().feeVnd() + " VND";
        }))
                .collect(Collectors.joining(" • "));
        return summary.isEmpty() ? "Chưa có lượt tham quan" : summary;
    }

    private ApplicationException missingTrip() {
        return new ApplicationException("ITINERARY_NOT_FOUND", "Không tìm thấy lịch trình có thể chỉnh sửa.");
    }

    private ApplicationException staleRevision() {
        return new ApplicationException("STALE_ITINERARY", "Lịch đã thay đổi. Mở lại chuyến để xem bản mới.");
    }
}
