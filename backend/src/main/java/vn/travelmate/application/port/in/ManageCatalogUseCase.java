package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.Attraction;
import vn.travelmate.domain.Destination;

public interface ManageCatalogUseCase {
    Catalog listCatalog();
    Destination addDestination(String name);
    Attraction addAttraction(AttractionInput input);
    void editDestination(String id, String name);
    void editAttraction(String id, AttractionInput input);
    void deactivateDestination(String id);
    void deactivateAttraction(String id);

    record Catalog(List<Destination> destinations, List<Attraction> attractions) {}

    record AttractionInput(String destinationId, String name, String interest,
                           Integer visitMinutes, Integer estimatedCostVnd) {}

    final class EntryNotFoundException extends RuntimeException {
        public EntryNotFoundException(String message) {
            super(message);
        }
    }
}
