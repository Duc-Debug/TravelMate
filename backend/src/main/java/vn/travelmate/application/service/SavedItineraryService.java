package vn.travelmate.application.service;

import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import vn.travelmate.application.exception.ApplicationException;
import vn.travelmate.application.port.in.CheckItineraryUseCase;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.SavedItineraryUseCase;
import vn.travelmate.application.port.out.SavedTripStore;
import vn.travelmate.application.port.out.ScheduleDataStore;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.SavedItinerary.Place;
import vn.travelmate.domain.model.SavedItinerary;

public final class SavedItineraryService implements SavedItineraryUseCase {
    private final CurrentSessionUseCase sessions;
    private final SavedTripStore trips;
    private final ScheduleDataStore schedule;
    private final CheckItineraryUseCase checker;

    public SavedItineraryService(CurrentSessionUseCase sessions, SavedTripStore trips,
            CheckItineraryUseCase checker, ScheduleDataStore schedule) {
        this.sessions = sessions;
        this.trips = trips;
        this.schedule = schedule;
        this.checker = checker;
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
        String email = traveler();
        var trip = load(email, tripId);
        var input = prepare(trip, revision, plan);
        var violations = checker.check(input);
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
        int totalVisits = trip.plan().stream().mapToInt(day -> day.visits().size()).sum();
        if (totalVisits == 0) {
            throw new DomainException("EMPTY_ITINERARY", "Không thể xác nhận lịch trình rỗng.");
        }
        var violations = checker.check(trip.rules().forPlan(trip.plan()));
        if (!violations.isEmpty()) {
            throw new DomainException("ITINERARY_HAS_VIOLATIONS", "Không thể xác nhận lịch trình còn vi phạm.");
        }
        if (!trips.confirmItinerary(email, tripId, revision)) {
            throw staleRevision();
        }
        return new Result(revision + 1, SavedItinerary.Status.CONFIRMED, List.of());
    }

    private String traveler() {
        var identity = sessions.currentSession()
                .orElseThrow(() -> new ApplicationException("SIGN_IN_REQUIRED", "Vui lòng đăng nhập để tiếp tục."))
                .identity();
        if (identity.role() != Role.TRAVELER) throw missingTrip();
        return identity.email();
    }

    private SavedItinerary load(String email, long tripId) {
        var trip = trips.findItinerary(email, tripId).orElseThrow(this::missingTrip);
        return new SavedItinerary(trip.tripId(), trip.title(), trip.revision(), trip.status(),
                TripItineraryRules.applyClosures(trip.rules(), schedule), trip.plan());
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
