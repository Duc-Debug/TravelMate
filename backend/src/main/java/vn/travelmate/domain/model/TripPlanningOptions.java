package vn.travelmate.domain.model;

import java.util.List;

public record TripPlanningOptions(List<City> cities, List<Selection> interests) {
    public TripPlanningOptions {
        cities = List.copyOf(cities);
        interests = List.copyOf(interests);
    }

    public record City(String id, String name, List<Selection> departurePoints) {
        public City {
            departurePoints = List.copyOf(departurePoints);
        }
    }

    public record Selection(String id, String name) {
    }
}
