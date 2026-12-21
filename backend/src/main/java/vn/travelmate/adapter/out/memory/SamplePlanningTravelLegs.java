package vn.travelmate.adapter.out.memory;

import java.util.Map;
import vn.travelmate.application.port.out.PlanningTravelLegs;
import vn.travelmate.domain.model.ItineraryCheck.Leg;

public final class SamplePlanningTravelLegs implements PlanningTravelLegs {
    private static final Map<Leg, Integer> DANANG_LEGS = Map.ofEntries(
            Map.entry(new Leg("da-nang-station", "museum"), 20),
            Map.entry(new Leg("da-nang-station", "market"), 15),
            Map.entry(new Leg("da-nang-station", "beach"), 25),
            Map.entry(new Leg("da-nang-airport", "museum"), 15),
            Map.entry(new Leg("da-nang-airport", "market"), 20),
            Map.entry(new Leg("da-nang-airport", "beach"), 25),
            Map.entry(new Leg("museum", "market"), 10),
            Map.entry(new Leg("market", "museum"), 15),
            Map.entry(new Leg("museum", "beach"), 20),
            Map.entry(new Leg("beach", "museum"), 25),
            Map.entry(new Leg("market", "beach"), 25),
            Map.entry(new Leg("beach", "market"), 20));

    @Override
    public Map<Leg, Integer> forCity(String cityId) {
        return "danang".equals(cityId) ? DANANG_LEGS : Map.of();
    }
}
