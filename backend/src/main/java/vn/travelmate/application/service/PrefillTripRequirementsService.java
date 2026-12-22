package vn.travelmate.application.service;

import vn.travelmate.application.port.in.PrefillTripRequirementsUseCase;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.application.port.out.TripRequirementsExtractor;
import vn.travelmate.domain.model.TripPrefillProposal;
import vn.travelmate.domain.policy.TripPrefillPolicy;

public record PrefillTripRequirementsService(TripRequirementsUseCase trips, TripRequirementsExtractor extractor,
                                              TripPrefillPolicy policy) implements PrefillTripRequirementsUseCase {
    @Override
    public TripPrefillProposal prefill(String description) {
        var options = trips.options();
        return policy.normalize(extractor.extract(description, options), options);
    }
}
