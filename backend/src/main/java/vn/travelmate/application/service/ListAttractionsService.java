package vn.travelmate.application.service;

import java.util.List;
import java.util.Optional;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.Attraction;

public final class ListAttractionsService implements ListAttractionsUseCase {
    private final AttractionCatalog catalog;

    public ListAttractionsService(AttractionCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<Attraction> listAttractions() {
        return catalog.findActive();
    }

    @Override
    public List<Attraction> suggestAttractions(String interest) {
        List<Attraction> candidates = listAttractions();
        if (interest.isBlank()) {
            return candidates;
        }
        String selectedInterest = interest.strip();
        return candidates.stream()
                .filter(attraction -> attraction.interest().equalsIgnoreCase(selectedInterest))
                .toList();
    }

    @Override
    public Optional<Attraction> findAttractionById(String id) {
        return catalog.findAttraction(id);
    }
}
