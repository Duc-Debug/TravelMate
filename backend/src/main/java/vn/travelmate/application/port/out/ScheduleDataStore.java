package vn.travelmate.application.port.out;

import java.time.LocalDate;
import java.util.List;
import vn.travelmate.domain.model.DayOpeningSchedule;
import vn.travelmate.domain.model.StartPoint;
import vn.travelmate.domain.model.TravelLeg;

public interface ScheduleDataStore {
    boolean hasActiveAttraction(String attractionId);

    boolean hasActiveCity(String cityId);

    List<LocalDate> closures(String attractionId);

    void setClosure(String attractionId, LocalDate date, boolean closed);

    List<DayOpeningSchedule> openingHours(String attractionId);

    void saveOpeningHours(String attractionId, List<DayOpeningSchedule> schedules);

    List<StartPoint> startPoints(String cityId);

    boolean saveStartPoint(StartPoint startPoint, boolean create);

    List<TravelLeg> travelLegs(String cityId);

    void saveTravelLegs(String cityId, List<TravelLeg> legs);
}
