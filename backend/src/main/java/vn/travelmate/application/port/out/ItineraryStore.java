package vn.travelmate.application.port.out;

import java.util.Optional;
import vn.travelmate.domain.SavedItinerary;

public interface ItineraryStore {
    void save(SavedItinerary itinerary);
    Optional<SavedItinerary> find(String id);
}
