package vn.travelmate.application.port.in;

import vn.travelmate.domain.model.TripPrefillProposal;

public interface PrefillTripRequirementsUseCase {
    TripPrefillProposal prefill(String description);
}
