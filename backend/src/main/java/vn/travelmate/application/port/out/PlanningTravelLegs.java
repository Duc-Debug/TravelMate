package vn.travelmate.application.port.out;

import java.util.Map;
import vn.travelmate.domain.model.ItineraryCheck.Leg;

public interface PlanningTravelLegs {
    Map<Leg, Integer> forCity(String cityId);
}
