package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.Interest;
import vn.travelmate.domain.model.City;

public interface ManageCatalogUseCase {
    List<Interest> interests();
    List<City> cities();
    City saveCity(String id, String name);
    Attraction saveAttraction(String id, String cityId, String name, String interestId, int minutes, int fee);
    void deactivateCity(String id);
    void deactivateAttraction(String id);
}
