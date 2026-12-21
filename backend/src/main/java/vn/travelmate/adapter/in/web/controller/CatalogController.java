package vn.travelmate.adapter.in.web.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.validation.SignInRequestValidator;
import vn.travelmate.application.port.in.RenameAttractionUseCase;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.domain.model.Attraction;

@RestController
@RequestMapping("/api/attractions")
public class CatalogController {
    private final ListAttractionsUseCase listAttractions;

    private final RenameAttractionUseCase access;

    public CatalogController(ListAttractionsUseCase listAttractions, RenameAttractionUseCase access) {
        this.access = access;
        this.listAttractions = listAttractions;
    }

    @GetMapping
    public List<AttractionResponse> attractions() {
        return listAttractions.listAttractions().stream()
                .map(AttractionResponse::from)
                .toList();
    }

    @PatchMapping(path = "/{id}", consumes = "application/json")
    public AttractionResponse rename(@PathVariable String id,
            @RequestHeader(name = SessionController.REQUEST_HEADER, required = false) String marker,
            @RequestBody RenameAttraction body) {
        SignInRequestValidator.requireRequestHeader(marker);
        return AttractionResponse.from(access.rename(id, body.name()));
    }

    public record RenameAttraction(String name) {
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
