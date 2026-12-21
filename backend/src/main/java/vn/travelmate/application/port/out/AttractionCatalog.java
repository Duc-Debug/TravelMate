package vn.travelmate.application.port.out;

import java.util.List;
import vn.travelmate.domain.Attraction;

public interface AttractionCatalog {
    List<Attraction> findActive();
}
