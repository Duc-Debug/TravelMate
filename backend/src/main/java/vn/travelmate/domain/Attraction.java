package vn.travelmate.domain;

public record Attraction(
        String id,
        String destinationId,
        String name,
        String interest,
        int visitMinutes,
        int estimatedCostVnd,
        boolean active
) {
    public Attraction {
        name = Destination.requireText(name, "Attraction name");
        interest = Destination.requireText(interest, "Interest");
        if (visitMinutes <= 0) {
            throw new IllegalArgumentException("Visit duration must be greater than zero.");
        }
        if (estimatedCostVnd < 0) {
            throw new IllegalArgumentException("Estimated cost must be zero or greater.");
        }
    }
}
