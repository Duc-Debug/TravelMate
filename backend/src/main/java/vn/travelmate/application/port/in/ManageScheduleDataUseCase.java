package vn.travelmate.application.port.in;

import java.time.LocalDate;
import java.util.List;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.DayOpeningSchedule;
import vn.travelmate.domain.model.StartPoint;
import vn.travelmate.domain.model.TravelLeg.FromKind;
import vn.travelmate.domain.model.TravelLeg;

public interface ManageScheduleDataUseCase {
    List<LocalDate> closures(String attractionId);

    void setClosure(String attractionId, LocalDate date, boolean closed);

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
