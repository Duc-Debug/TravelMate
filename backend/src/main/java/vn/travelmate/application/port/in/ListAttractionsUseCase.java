package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.Attraction;

public interface ListAttractionsUseCase {
    List<Attraction> listAttractions();
}
