package vn.travelmate.application.port.out;

import java.util.List;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.City;

public interface CatalogStore extends AttractionCatalog {
    List<City> cities();
    boolean saveCity(City city, boolean create);
    boolean saveAttraction(Attraction attraction, boolean create);
    boolean deactivateCity(String id);
    boolean deactivateAttraction(String id);
}
