package vn.travelmate.adapter.out.sqlite;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import vn.travelmate.adapter.out.memory.InMemoryAttractionCatalog;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;
import vn.travelmate.domain.model.ItineraryCheck.Visit;
import vn.travelmate.domain.model.ItineraryCheck.Window;
import vn.travelmate.domain.model.SavedItinerary.Place;
import vn.travelmate.domain.model.SavedItinerary.Rules;
import vn.travelmate.domain.model.SavedItinerary.TravelLeg;

final class DemoSavedItinerary {
    static final LocalDate DATE = LocalDate.of(2027, 6, 5);
    private static final Attraction MUSEUM = InMemoryAttractionCatalog.MUSEUM;
    static final String LEGACY_SUMMARY = "09:00 · Bảo tàng Điêu khắc Chăm";
    static final String SUMMARY = "09:00 · " + MUSEUM.visitSnapshot();
    static final Rules RULES = rules(place(MUSEUM.id(), MUSEUM.name(), MUSEUM.estimatedCostVnd(), MUSEUM.visitMinutes(), 1020));
    static final Rules LEGACY_RULES = rules(place("museum", "Bảo tàng Điêu khắc Chăm", 60000, 45, 1020));
    static final List<PlanDay> PLAN = List.of(new PlanDay(DATE, List.of(new Visit(MUSEUM.id(), 540))));

    private DemoSavedItinerary() {}

    private static Rules rules(Place museum) {
        return new Rules(100000, Map.of(DATE, new DayRules("hotel", new Window(510, 1020))),
            List.of(museum,
                    place("market", "Chợ Hàn", 0, 45, 1080),
                    place("mountain", "Ngũ Hành Sơn", 50000, 60, 990)),
            List.of(new TravelLeg("hotel", "museum", 15), new TravelLeg("hotel", "market", 15),
                    new TravelLeg("hotel", "mountain", 25), new TravelLeg("museum", "market", 10),
                    new TravelLeg("museum", "mountain", 25), new TravelLeg("market", "museum", 10),
                    new TravelLeg("market", "mountain", 25), new TravelLeg("mountain", "museum", 25),
                    new TravelLeg("mountain", "market", 25)));
    }

    private static Place place(String id, String name, long fee, int visitMinutes, int closes) {
        return new Place(id, name, new AttractionRules(true, visitMinutes, fee,
                Map.of(DATE, List.of(new Window(480, closes)))));
    }
}
