package vn.travelmate.application.service;

import vn.travelmate.application.exception.AccessException;
import vn.travelmate.application.exception.AccessException.Reason;
import vn.travelmate.application.port.in.CurrentSessionUseCase;
import vn.travelmate.application.port.in.UpdateAttractionUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.validation.DomainGuards;

public final class UpdateAttractionService implements UpdateAttractionUseCase {
    private final CurrentSessionUseCase sessions;
    private final AttractionCatalog catalog;

    public UpdateAttractionService(CurrentSessionUseCase sessions, AttractionCatalog catalog) {
        this.sessions = sessions;
        this.catalog = catalog;
    }

    @Override
    public Attraction update(String id, UpdateAttraction update) {
        var session = sessions.currentSession().orElseThrow(() -> new AccessException(Reason.SIGN_IN_REQUIRED));
        if (!session.identity().canManageCatalog()) {
            throw new AccessException(Reason.FORBIDDEN);
        }
        int visitMinutes = DomainGuards.requireNonNull(update.visitMinutes(), "INVALID_VISIT_MINUTES",
                "Vui lòng nhập thời lượng tham quan.");
        int cost = DomainGuards.requireNonNull(update.estimatedCostVnd(), "INVALID_ESTIMATED_COST",
                "Vui lòng nhập chi phí dự kiến.");
        var attraction = new Attraction(id, update.name(), update.interest(), visitMinutes, cost);
        if (!catalog.replace(attraction)) {
            throw new AccessException(Reason.NOT_FOUND);
        }
        return attraction;
    }
}
