package vn.travelmate.application.port.out;

import vn.travelmate.domain.model.ExtractedTripRequirements;
import vn.travelmate.domain.model.TripPlanningOptions;

public interface TripRequirementsExtractor {
    ExtractedTripRequirements extract(String description, TripPlanningOptions options);
}
