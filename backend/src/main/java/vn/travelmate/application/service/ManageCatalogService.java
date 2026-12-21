package vn.travelmate.application.service;

import java.util.UUID;
import vn.travelmate.application.port.in.ManageCatalogUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.domain.Attraction;
import vn.travelmate.domain.Destination;

public final class ManageCatalogService implements ManageCatalogUseCase {
    private final AttractionCatalog catalog;

    public ManageCatalogService(AttractionCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public Catalog listCatalog() {
        var attractions = catalog.findAttractions();
        return new Catalog(catalog.findDestinations(), attractions);
    }

    @Override
    public Destination addDestination(String name) {
        var destination = new Destination(UUID.randomUUID().toString(), name, true);
        catalog.addDestination(destination);
        return destination;
    }

    @Override
    public Attraction addAttraction(AttractionInput input) {
        var attraction = validateAttraction(UUID.randomUUID().toString(), input);
        catalog.addAttraction(attraction);
        return attraction;
    }

    @Override
    public void editDestination(String id, String name) {
        var destination = new Destination(id, name, true);
        requireFound(catalog.renameDestination(id, destination.name()), "Destination");
    }

    @Override
    public void editAttraction(String id, AttractionInput input) {
        requireFound(catalog.updateAttraction(validateAttraction(id, input)), "Attraction");
    }

    @Override
    public void deactivateDestination(String id) {
        requireFound(catalog.deactivateDestination(id), "Destination");
    }

    @Override
    public void deactivateAttraction(String id) {
        requireFound(catalog.deactivateAttraction(id), "Attraction");
    }

    private Attraction validateAttraction(String id, AttractionInput input) {
        if (input.destinationId() == null || catalog.findDestination(input.destinationId()).isEmpty()) {
            throw new IllegalArgumentException("Choose an existing destination.");
        }
        if (input.visitMinutes() == null || input.estimatedCostVnd() == null) {
            throw new IllegalArgumentException("Visit duration and estimated cost are required.");
        }
        return new Attraction(id, input.destinationId(), input.name(), input.interest(),
                input.visitMinutes(), input.estimatedCostVnd(), true);
    }

    private static void requireFound(boolean found, String entry) {
        if (!found) {
            throw new EntryNotFoundException(entry + " was not found.");
        }
    }
}
