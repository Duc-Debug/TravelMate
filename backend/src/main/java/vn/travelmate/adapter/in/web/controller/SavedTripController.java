package vn.travelmate.adapter.in.web.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.application.port.in.ListSavedTripsUseCase;

@RestController
@RequestMapping("/api/trips")
public class SavedTripController {
    private final ListSavedTripsUseCase trips;

    public SavedTripController(ListSavedTripsUseCase trips) {
        this.trips = trips;
    }

    @GetMapping
    public ResponseEntity<List<TripResponse>> list() {
        var result = trips.listSavedTrips().orElseThrow(SessionApiException::signInRequired);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result.stream()
                .map(trip -> new TripResponse(trip.id(), trip.title(), trip.date(), trip.itinerary()))
                .toList());
    }

    public record TripResponse(long id, String title, LocalDate date, String itinerary) {
    }
}
