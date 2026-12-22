package vn.travelmate.application.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.ScheduleDataStore;
import vn.travelmate.domain.model.DayOpeningSchedule;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.Window;
import vn.travelmate.domain.model.SavedItinerary.Place;
import vn.travelmate.domain.model.SavedItinerary.Rules;
import vn.travelmate.domain.model.SavedItinerary.TravelLeg;
import vn.travelmate.domain.model.SavedItinerary;
import vn.travelmate.domain.model.TravelLeg.FromKind;
import vn.travelmate.domain.model.TripRequirements;

final class TripItineraryRules {
    private final CatalogStore catalog;
    private final ScheduleDataStore schedule;

    SavedItinerary.Rules effective(SavedItinerary.Rules rules) {
        return applyClosures(rules, schedule);
    }

    static SavedItinerary.Rules applyClosures(SavedItinerary.Rules rules, ScheduleDataStore schedule) {
        var places = rules.attractions().stream()
                .map(place -> place.withClosures(schedule.closures(place.id()))).toList();
        return new SavedItinerary.Rules(rules.budgetVnd(), rules.days(), places, rules.travelLegs());
    }

    TripItineraryRules(CatalogStore catalog, ScheduleDataStore schedule) {
        this.catalog = catalog;
        this.schedule = schedule;
    }

    Rules build(TripRequirements requirements, List<Place> savedPlaces) {
        var days = new LinkedHashMap<LocalDate, DayRules>();
        requirements.days().forEach(day -> days.put(day.date(),
                new DayRules(day.departurePointId(), new Window(minutes(day.startTime()), minutes(day.endTime())))));
        var places = new LinkedHashMap<String, Place>();
        savedPlaces.forEach(place -> places.put(place.id(), place));
        var active = new HashSet<String>();
        catalog.findAll().stream().filter(place -> place.cityId().equals(requirements.cityId())).forEach(place -> {
            active.add(place.id());
            places.putIfAbsent(place.id(), new Place(place.id(), place.name(), new AttractionRules(
                    true, place.visitMinutes(), place.estimatedCostVnd(), Map.of())));
        });
        var snapshots = places.values().stream().map(place -> {
            var hours = schedule.openingHours(place.id());
            var windows = new LinkedHashMap<LocalDate, List<Window>>();
            days.keySet().forEach(date -> windows.put(date, hours.stream()
                    .filter(day -> day.dayOfWeek() == date.getDayOfWeek() && !day.closed())
                    .map(DayOpeningSchedule::windows).flatMap(List::stream)
                    .map(window -> new Window(minutes(window.openTime()), minutes(window.closeTime()))).toList()));
            var old = place.rules();
            return new Place(place.id(), place.name(), new AttractionRules(active.contains(place.id()),
                    old.visitMinutes(), old.feeVnd(), windows));
        }).toList();
        var origins = days.values().stream().map(DayRules::startPointId).collect(java.util.stream.Collectors.toSet());
        var legs = schedule.travelLegs(requirements.cityId()).stream()
                .filter(leg -> places.containsKey(leg.toAttractionId())
                        && (leg.fromKind() == FromKind.START_POINT ? origins.contains(leg.fromId())
                        : places.containsKey(leg.fromId())))
                .map(leg -> new TravelLeg(leg.fromId(), leg.toAttractionId(), leg.minutes())).toList();
        return new Rules(requirements.budgetVnd(), days, snapshots, legs);
    }

    private int minutes(LocalTime time) {
        return time.toSecondOfDay() / 60;
    }
}
