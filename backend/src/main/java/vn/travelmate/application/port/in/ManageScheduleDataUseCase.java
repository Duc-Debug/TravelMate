package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.DayOpeningSchedule;
import vn.travelmate.domain.model.StartPoint;
import vn.travelmate.domain.model.TravelLeg;
import vn.travelmate.domain.model.TravelLeg.FromKind;

public interface ManageScheduleDataUseCase {
    List<DayOpeningSchedule> openingHours(String attractionId);

    List<DayOpeningSchedule> saveOpeningHours(String attractionId, List<DayOpeningSchedule> schedules);

    List<StartPoint> startPoints(String cityId);

    StartPoint saveStartPoint(String cityId, String id, String name);

    CityTravelLegs travelLegs(String cityId);

    CityTravelLegs saveTravelLegs(String cityId, List<TravelLeg> legs);

    record MissingTravelLeg(FromKind fromKind, String fromId, String toAttractionId) {
    }

    record CityTravelLegs(
            List<StartPoint> startPoints,
            List<Attraction> attractions,
            List<TravelLeg> legs,
            List<MissingTravelLeg> missingLegs
    ) {
    }
}
