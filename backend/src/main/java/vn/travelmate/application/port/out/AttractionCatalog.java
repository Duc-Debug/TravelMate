package vn.travelmate.application.port.out;

import java.util.List;
import java.util.Optional;
import vn.travelmate.domain.model.Attraction;

public interface AttractionCatalog {
    List<Attraction> findAll();

    Optional<Attraction> rename(String id, String name);
}
