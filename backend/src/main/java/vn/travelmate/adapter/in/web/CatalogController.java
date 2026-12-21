package vn.travelmate.adapter.in.web;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.domain.Attraction;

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

    @GetMapping("/{id}")
    public ResponseEntity<AttractionResponse> attraction(@PathVariable String id) {
        return ResponseEntity.of(listAttractions.findAttractionById(id).map(AttractionResponse::from));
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
