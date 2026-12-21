package vn.travelmate.application.port.in;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.SavedItinerary;

public interface SavedItineraryUseCase {
    SavedItinerary save(String title, List<String> attractionIds);
    Optional<SavedItinerary> reopen(String id);

    final class AttractionUnavailableException extends RuntimeException {
        public AttractionUnavailableException() {
            super("A selected attraction is unavailable. Refresh the suggestions and try again.");
        }
    }
}
