package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.City;

public interface ManageCatalogUseCase {
    List<City> cities();
    City saveCity(String id, String name);
    Attraction saveAttraction(String id, String cityId, String name, String interest, int minutes, int fee);
    void deactivateCity(String id);
    void deactivateAttraction(String id);
}
