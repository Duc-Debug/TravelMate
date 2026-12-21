package vn.travelmate.adapter.in.web.controller;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.validation.WriteRequestValidator;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.in.UpdateAttractionUseCase;
import vn.travelmate.application.port.in.UpdateAttractionUseCase.UpdateAttraction;
import vn.travelmate.domain.model.Attraction;

@RestController
@RequestMapping("/api/attractions")
public class CatalogController {
    private final ListAttractionsUseCase listAttractions;

    private final UpdateAttractionUseCase updateAttraction;

    public CatalogController(ListAttractionsUseCase listAttractions, UpdateAttractionUseCase updateAttraction) {
        this.listAttractions = listAttractions;
        this.updateAttraction = updateAttraction;
    }

    @GetMapping
    public List<AttractionResponse> attractions() {
        return listAttractions.listAttractions().stream()
                .map(AttractionResponse::from)
                .toList();
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AttractionResponse update(@PathVariable("id") String id,
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String requestHeader,
            @RequestBody AttractionUpdateRequest request) {
        WriteRequestValidator.requireHeader(requestHeader);
        return AttractionResponse.from(updateAttraction.update(id, new UpdateAttraction(
                request.name(), request.interest(), request.visitMinutes(), request.estimatedCostVnd())));
    }

    public record AttractionUpdateRequest(String name, String interest, Integer visitMinutes, Integer estimatedCostVnd) {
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
