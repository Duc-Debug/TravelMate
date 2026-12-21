package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.ItineraryCheck;
import vn.travelmate.domain.model.ItineraryCheck.Violation;

public interface CheckItineraryUseCase {
    List<Violation> check(ItineraryCheck input);
}
