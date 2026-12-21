package vn.travelmate.application.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.in.SavedItineraryUseCase;
import vn.travelmate.application.port.out.ItineraryStore;
import vn.travelmate.domain.Attraction;
import vn.travelmate.domain.SavedItinerary;
import vn.travelmate.domain.SavedItinerary.Visit;

public final class SavedItineraryService implements SavedItineraryUseCase {
    private final ItineraryStore store;
    private final ListAttractionsUseCase catalog;

    public SavedItineraryService(ItineraryStore store, ListAttractionsUseCase catalog) {
        this.store = store;
        this.catalog = catalog;
    }

    @Override
    public SavedItinerary save(String title, List<String> attractionIds) {
        if (attractionIds == null || attractionIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one attraction.");
        }
        if (attractionIds.stream().anyMatch(id -> id == null || id.isBlank())
                || new HashSet<>(attractionIds).size() != attractionIds.size()) {
            throw new IllegalArgumentException("Select each attraction once.");
        }

        var activeAttractions = catalog.listAttractions().stream()
                .collect(Collectors.toMap(Attraction::id, Function.identity()));
        List<Visit> visits = new ArrayList<>(attractionIds.size());
        for (String id : attractionIds) {
            Attraction attraction = activeAttractions.get(id);
            if (attraction == null) {
                throw new AttractionUnavailableException();
            }
            visits.add(Visit.from(attraction));
        }

        var itinerary = new SavedItinerary(UUID.randomUUID().toString(), title, visits);
        store.save(itinerary);
        return itinerary;
    }

    @Override
    public Optional<SavedItinerary> reopen(String id) {
        return store.find(id);
    }
}
