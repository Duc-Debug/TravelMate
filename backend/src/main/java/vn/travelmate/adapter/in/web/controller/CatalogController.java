package vn.travelmate.adapter.in.web.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.domain.model.Attraction;

@RestController
@RequestMapping("/api/attractions")
public class CatalogController {
    private final ListAttractionsUseCase listAttractions;

    public CatalogController(ListAttractionsUseCase listAttractions) {
        this.listAttractions = listAttractions;
    }

    @GetMapping
    public List<AttractionResponse> attractions() {
        return listAttractions.listAttractions().stream()
                .map(AttractionResponse::from)
                .toList();
    }

    public record AttractionResponse(
            String id, String name, String interest, int visitMinutes, int estimatedCostVnd
    ) {
        private static AttractionResponse from(Attraction attraction) {
            return new AttractionResponse(attraction.id(), attraction.name(), attraction.interest(),
                    attraction.visitMinutes(), attraction.estimatedCostVnd());
        }
    }
}
