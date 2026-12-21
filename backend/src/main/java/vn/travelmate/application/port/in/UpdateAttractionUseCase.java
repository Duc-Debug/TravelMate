package vn.travelmate.application.port.in;

import vn.travelmate.domain.model.Attraction;

public interface UpdateAttractionUseCase {
    Attraction update(String id, UpdateAttraction update);

    record UpdateAttraction(String name, String interest, Integer visitMinutes, Integer estimatedCostVnd) {
    }
}
