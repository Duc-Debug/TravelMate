package vn.travelmate.adapter.in.web.controller;

import java.time.LocalDate;
import vn.travelmate.domain.model.SavedTrip;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.adapter.in.web.validation.SignInRequestValidator;
import vn.travelmate.application.port.in.ManageTripUseCase;
import vn.travelmate.application.port.in.ListSavedTripsUseCase;

@RestController
@RequestMapping("/api/trips")
public class SavedTripController {
    private final ListSavedTripsUseCase trips;

    private final ManageTripUseCase access;

    public SavedTripController(ListSavedTripsUseCase trips, ManageTripUseCase access) {
        this.access = access;
        this.trips = trips;
    }

    @GetMapping
    public ResponseEntity<List<TripResponse>> list() {
        var result = trips.listSavedTrips().orElseThrow(SessionApiException::signInRequired);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result.stream()
                .map(TripResponse::from)
                .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TripResponse> read(@PathVariable long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(TripResponse.from(access.read(id)));
    }

    @PatchMapping(path = "/{id}", consumes = "application/json")
    public ResponseEntity<TripResponse> rename(@PathVariable long id,
            @RequestHeader(name = SessionController.REQUEST_HEADER, required = false) String marker,
            @RequestBody RenameTrip body) {
        SignInRequestValidator.requireRequestHeader(marker);
        var trip = access.rename(id, body.title());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(TripResponse.from(trip));
    }

    public record RenameTrip(String title) {
    }

    public record TripResponse(long id, String title, LocalDate date, String itinerary) {
        private static TripResponse from(SavedTrip trip) {
            return new TripResponse(trip.id(), trip.title(), trip.date(), trip.itinerary());
        }
    }
}
