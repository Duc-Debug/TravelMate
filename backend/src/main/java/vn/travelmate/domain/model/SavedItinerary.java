package vn.travelmate.domain.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import vn.travelmate.domain.model.ItineraryCheck.AttractionRules;
import vn.travelmate.domain.model.ItineraryCheck.DayRules;
import vn.travelmate.domain.model.ItineraryCheck.Leg;
import vn.travelmate.domain.model.ItineraryCheck.PlanDay;

public record SavedItinerary(long tripId, String title, long revision, Status status, Rules rules, List<PlanDay> plan) {
    public enum Status {
        DRAFT, CONFIRMED
    }

    public record Rules(long budgetVnd, Map<LocalDate, DayRules> days, List<Place> attractions,
                        List<TravelLeg> travelLegs) {
        public ItineraryCheck forPlan(List<PlanDay> plan) {
            return new ItineraryCheck(budgetVnd, days,
                    attractions.stream().collect(Collectors.toMap(Place::id, Place::rules)),
                    travelLegs.stream().collect(Collectors.toMap(leg -> new Leg(leg.from(), leg.to()), TravelLeg::minutes)),
                    plan);
        }
    }

    public record Place(String id, String name, AttractionRules rules) {}

    public record TravelLeg(String from, String to, int minutes) {}
}
