package vn.travelmate.application.port.out;

import java.util.List;
import vn.travelmate.domain.model.Attraction;

public interface AttractionCatalog {
    List<Attraction> findAll();

    boolean replace(Attraction attraction);
}
