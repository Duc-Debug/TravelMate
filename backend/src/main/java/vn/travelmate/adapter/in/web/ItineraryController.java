package vn.travelmate.adapter.in.web;

import java.net.URI;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.application.port.in.SavedItineraryUseCase;
import vn.travelmate.application.port.in.SavedItineraryUseCase.AttractionUnavailableException;
import vn.travelmate.domain.SavedItinerary;

@RestController
@RequestMapping("/api/itineraries")
public class ItineraryController {
    private final SavedItineraryUseCase itineraries;

    public ItineraryController(SavedItineraryUseCase itineraries) {
        this.itineraries = itineraries;
    }

    @PostMapping
    public ResponseEntity<SavedItinerary> save(@RequestBody ItineraryInput input) {
        SavedItinerary saved = itineraries.save(input.title(), input.attractionIds());
        return ResponseEntity.created(URI.create("/api/itineraries/" + saved.id()))
                .cacheControl(CacheControl.noStore())
                .body(saved);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SavedItinerary> reopen(@PathVariable String id) {
        return itineraries.reopen(id)
                .map(itinerary -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(itinerary))
                .orElseGet(() -> ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalidInput(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(AttractionUnavailableException.class)
    ProblemDetail unavailableAttraction(AttractionUnavailableException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, error.getMessage());
    }

    public record ItineraryInput(String title, List<String> attractionIds) {}
}
