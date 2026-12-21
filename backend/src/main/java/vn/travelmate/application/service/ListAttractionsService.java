package vn.travelmate.application.service;

import java.util.List;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.model.Attraction;

public final class ListAttractionsService implements ListAttractionsUseCase {
    private final AttractionCatalog catalog;

    public ListAttractionsService(AttractionCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<Attraction> listAttractions() {
        return catalog.findAll();
    }
}
