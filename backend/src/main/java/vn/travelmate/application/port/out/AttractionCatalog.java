package vn.travelmate.application.port.out;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.Attraction;
import vn.travelmate.domain.Destination;

public interface AttractionCatalog {
    List<Attraction> findActive();
    Optional<Attraction> findAttraction(String id);

    List<Destination> findDestinations();
    List<Attraction> findAttractions();
    Optional<Destination> findDestination(String id);
    void addDestination(Destination destination);
    void addAttraction(Attraction attraction);
    boolean renameDestination(String id, String name);
    boolean updateAttraction(Attraction attraction);
    boolean deactivateDestination(String id);
    boolean deactivateAttraction(String id);
}
