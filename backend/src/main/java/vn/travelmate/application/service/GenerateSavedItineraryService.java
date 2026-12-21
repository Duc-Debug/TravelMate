package vn.travelmate.application.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import vn.travelmate.application.port.in.GenerateItineraryUseCase;
import vn.travelmate.application.port.in.GenerateSavedItineraryUseCase;
import vn.travelmate.application.port.in.RankAttractionsUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.application.port.out.CatalogStore;
import vn.travelmate.application.port.out.PlanningTravelLegs;
import vn.travelmate.domain.model.InterestPreference;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.Window;
import vn.travelmate.domain.model.RecommendationRequest;
import vn.travelmate.domain.model.TripPlanningOptions.Selection;

public final class GenerateSavedItineraryService implements GenerateSavedItineraryUseCase {
    private final TripRequirementsUseCase trips;
    private final RankAttractionsUseCase ranking;
    private final CatalogStore catalog;
    private final PlanningTravelLegs legs;
    private final GenerateItineraryUseCase generator;

    public GenerateSavedItineraryService(TripRequirementsUseCase trips, RankAttractionsUseCase ranking,
            CatalogStore catalog, PlanningTravelLegs legs, GenerateItineraryUseCase generator) {
        this.trips = trips;
        this.ranking = ranking;
        this.catalog = catalog;
        this.legs = legs;
        this.generator = generator;
    }

    @Override
    public Result generate(long tripId) {
        var saved = trips.get(tripId);
        var requirements = saved.requirements();
        var options = trips.options();
        var interests = options.interests().stream().collect(Collectors.toMap(Selection::id, Selection::name));
        var preferences = requirements.interests().entrySet().stream()
                .map(entry -> new InterestPreference(interests.getOrDefault(entry.getKey(), entry.getKey()), entry.getValue()))
                .toList();
        var activeIds = catalog.findAll().stream().filter(item -> item.cityId().equals(requirements.cityId()))
                .map(item -> item.id()).collect(Collectors.toSet());
        var ranked = ranking.rank(new RecommendationRequest(saved.cityName(),
                (int) Math.min(Integer.MAX_VALUE, requirements.budgetVnd()), preferences)).items().stream()
                .filter(item -> activeIds.contains(item.attraction().id())).toList();
        var days = new HashMap<LocalDate, DayRules>();
        requirements.days().forEach(day -> days.put(day.date(), new DayRules(day.departurePointId(),
                new Window(minutes(day.startTime()), minutes(day.endTime())))));
        var attractions = new HashMap<String, AttractionRules>();
        var names = new HashMap<>(saved.departurePointNames());
        for (var item : ranked) {
            var attraction = item.attraction();
            var windows = openingWindows(attraction.openingHours());
            var byDate = new HashMap<LocalDate, List<Window>>();
            days.keySet().forEach(date -> byDate.put(date, windows));
            attractions.put(attraction.id(), new AttractionRules(attraction.active(), attraction.visitMinutes(),
                    attraction.estimatedCostVnd(), Map.copyOf(byDate)));
            names.put(attraction.id(), attraction.name());
        }
        var input = new ItineraryCheck(requirements.budgetVnd(), Map.copyOf(days), Map.copyOf(attractions),
                legs.forCity(requirements.cityId()), List.of());
        var result = generator.generate(input, ranked.stream().map(item -> item.attraction().id()).toList());
        return new Result(result, Map.copyOf(days), Map.copyOf(names), requirements.budgetVnd(), saved.cityName());
    }

    private static List<Window> openingWindows(String hours) {
        try {
            String[] bounds = hours.split("–", -1);
            if (bounds.length != 2) return List.of();
            int start = minutes(LocalTime.parse(bounds[0].trim()));
            int end = minutes(LocalTime.parse(bounds[1].trim()));
            return start < end ? List.of(new Window(start, end)) : List.of();
        } catch (java.time.format.DateTimeParseException invalid) {
            return List.of();
        }
    }

    private static int minutes(LocalTime time) {
        return time.toSecondOfDay() / 60;
    }
}
