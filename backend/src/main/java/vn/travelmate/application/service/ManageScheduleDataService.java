package vn.travelmate.application.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import vn.travelmate.application.exception.ApplicationException;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.ManageScheduleDataUseCase;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.ScheduleDataStore;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.AccountIdentity.Role;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.DayOpeningSchedule;
import vn.travelmate.domain.model.StartPoint;
import vn.travelmate.domain.model.TravelLeg.FromKind;
import vn.travelmate.domain.model.TravelLeg;

public record ManageScheduleDataService(
        ScheduleDataStore store,
        CatalogStore catalog,
        CurrentSessionUseCase sessions
) implements ManageScheduleDataUseCase {
    @Override
    public List<LocalDate> closures(String attractionId) {
        if (!store.hasActiveAttraction(attractionId)) throw missing();
        return store.closures(attractionId);
    }

    @Override
    public void setClosure(String attractionId, LocalDate date, boolean closed) {
        requireAdmin();
        if (!store.hasActiveAttraction(attractionId)) throw missing();
        store.setClosure(attractionId, date, closed);
    }

    private void requireAdmin() {
        var session = sessions.currentSession().orElseThrow(() ->
                new ApplicationException("SIGN_IN_REQUIRED", "Vui lòng đăng nhập để tiếp tục."));
        if (session.identity().role() != Role.ADMINISTRATOR) {
            throw new ApplicationException("FORBIDDEN", "Chỉ quản trị viên được cập nhật giờ và chặng.");
        }
    }

    private ApplicationException missing() {
        return new ApplicationException("NOT_FOUND", "Không tìm thấy mục đang hoạt động.");
    }

    @Override
    public List<DayOpeningSchedule> openingHours(String attractionId) {
        if (!store.hasActiveAttraction(attractionId)) {
            throw missing();
        }
        return normalizeSchedules(store.openingHours(attractionId));
    }

    @Override
    public List<DayOpeningSchedule> saveOpeningHours(String attractionId, List<DayOpeningSchedule> schedules) {
        requireAdmin();
        if (!store.hasActiveAttraction(attractionId)) {
            throw missing();
        }
        Map<DayOfWeek, DayOpeningSchedule> byDay = new EnumMap<>(DayOfWeek.class);
        for (var schedule : schedules) {
            if (byDay.put(schedule.dayOfWeek(), schedule) != null) {
                throw new DomainException("INVALID_DAY_OF_WEEK", "Mỗi ngày trong tuần chỉ được khai báo một lần.");
            }
        }
        var normalized = normalizeSchedules(List.copyOf(byDay.values()));
        store.saveOpeningHours(attractionId, normalized);
        return normalized;
    }

    @Override
    public List<StartPoint> startPoints(String cityId) {
        if (!store.hasActiveCity(cityId)) {
            throw missing();
        }
        return store.startPoints(cityId);
    }

    @Override
    public StartPoint saveStartPoint(String cityId, String id, String name) {
        requireAdmin();
        if (!store.hasActiveCity(cityId)) {
            throw missing();
        }
        var startPoint = new StartPoint(id == null ? UUID.randomUUID().toString() : id, cityId, name);
        if (!store.saveStartPoint(startPoint, id == null)) {
            throw missing();
        }
        return startPoint;
    }

    @Override
    public CityTravelLegs travelLegs(String cityId) {
        if (!store.hasActiveCity(cityId)) {
            throw missing();
        }
        return buildCityTravelLegs(cityId, store.travelLegs(cityId));
    }

    @Override
    public CityTravelLegs saveTravelLegs(String cityId, List<TravelLeg> legs) {
        requireAdmin();
        if (!store.hasActiveCity(cityId)) {
            throw missing();
        }
        Set<String> startPointIds = new HashSet<>();
        for (var point : store.startPoints(cityId)) {
            startPointIds.add(point.id());
        }
        Set<String> attractionIds = new HashSet<>();
        for (var attraction : activeCityAttractions(cityId)) {
            attractionIds.add(attraction.id());
        }
        Set<String> seenPairs = new HashSet<>();
        for (var leg : legs) {
            if (!cityId.equals(leg.cityId())) {
                throw new DomainException("INVALID_TRAVEL_LEG", "Chặng di chuyển phải thuộc đúng thành phố.");
            }
            if (leg.fromKind() == FromKind.START_POINT && !startPointIds.contains(leg.fromId())) {
                throw new DomainException("INVALID_TRAVEL_LEG", "Điểm xuất phát không tồn tại trong thành phố.");
            }
            if (leg.fromKind() == FromKind.ATTRACTION && !attractionIds.contains(leg.fromId())) {
                throw new DomainException("INVALID_TRAVEL_LEG", "Điểm tham quan đi không tồn tại trong thành phố.");
            }
            if (!attractionIds.contains(leg.toAttractionId())) {
                throw new DomainException("INVALID_TRAVEL_LEG", "Điểm tham quan đến không tồn tại trong thành phố.");
            }
            String key = leg.fromKind().name() + ":" + leg.fromId() + "->" + leg.toAttractionId();
            if (!seenPairs.add(key)) {
                throw new DomainException("INVALID_TRAVEL_LEG", "Không được khai báo trùng chiều chặng di chuyển.");
            }
        }
        store.saveTravelLegs(cityId, legs);
        return buildCityTravelLegs(cityId, store.travelLegs(cityId));
    }

    private List<Attraction> activeCityAttractions(String cityId) {
        return catalog.findAll().stream()
                .filter(attraction -> attraction.cityId().equals(cityId))
                .toList();
    }

    private CityTravelLegs buildCityTravelLegs(String cityId, List<TravelLeg> legs) {
        var startPoints = store.startPoints(cityId);
        var attractions = activeCityAttractions(cityId);
        Set<String> presentKeys = new HashSet<>();
        for (var leg : legs) {
            presentKeys.add(leg.fromKind().name() + ":" + leg.fromId() + "->" + leg.toAttractionId());
        }
        List<MissingTravelLeg> missingLegs = new ArrayList<>();
        for (var startPoint : startPoints) {
            for (var to : attractions) {
                String key = FromKind.START_POINT.name() + ":" + startPoint.id() + "->" + to.id();
                if (!presentKeys.contains(key)) {
                    missingLegs.add(new MissingTravelLeg(FromKind.START_POINT, startPoint.id(), to.id()));
                }
            }
        }
        for (var from : attractions) {
            for (var to : attractions) {
                if (from.id().equals(to.id())) {
                    continue;
                }
                String key = FromKind.ATTRACTION.name() + ":" + from.id() + "->" + to.id();
                if (!presentKeys.contains(key)) {
                    missingLegs.add(new MissingTravelLeg(FromKind.ATTRACTION, from.id(), to.id()));
                }
            }
        }
        return new CityTravelLegs(startPoints, attractions, legs, List.copyOf(missingLegs));
    }

    private static List<DayOpeningSchedule> normalizeSchedules(List<DayOpeningSchedule> schedules) {
        Map<DayOfWeek, DayOpeningSchedule> byDay = new EnumMap<>(DayOfWeek.class);
        for (var schedule : schedules) {
            byDay.put(schedule.dayOfWeek(), schedule);
        }
        List<DayOpeningSchedule> ordered = new ArrayList<>(7);
        for (DayOfWeek day : DayOfWeek.values()) {
            ordered.add(byDay.getOrDefault(day, new DayOpeningSchedule(day, false, List.of())));
        }
        return List.copyOf(ordered);
    }
}
