package vn.travelmate.domain;

import java.util.List;

public record SavedItinerary(String id, String title, List<Visit> visits) {
    public SavedItinerary {
        if (title == null || title.isBlank() || title.strip().length() > 200) {
            throw new IllegalArgumentException("Itinerary title must contain 1 to 200 characters.");
        }
        title = title.strip();
        if (visits.isEmpty()) {
            throw new IllegalArgumentException("Select at least one attraction.");
        }
        visits = List.copyOf(visits);
    }

    public record Visit(String attractionId, String name, String interest, int visitMinutes, int estimatedCostVnd) {
        public static Visit from(Attraction attraction) {
            return new Visit(attraction.id(), attraction.name(), attraction.interest(),
                    attraction.visitMinutes(), attraction.estimatedCostVnd());
        }
    }
}
