package vn.travelmate.application.port.in;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.Attraction;

public interface ListAttractionsUseCase {
    List<Attraction> listAttractions();
    List<Attraction> suggestAttractions(String interest);

    /** Resolve an existing itinerary reference, including inactive catalog entries. */
    Optional<Attraction> findAttractionById(String id);
}
