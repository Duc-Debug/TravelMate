package vn.travelmate.domain;

public record Attraction(
        String id,
        String name,
        String interest,
        int visitMinutes,
        int estimatedCostVnd
) {}
