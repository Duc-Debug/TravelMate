package vn.travelmate.application.port.in;

import vn.travelmate.domain.model.Attraction;

public interface RenameAttractionUseCase {
    Attraction rename(String id, String name);
}
