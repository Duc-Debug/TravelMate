package vn.travelmate.adapter.in.web.controller;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.adapter.in.web.validation.SavedTripRequestValidator;
import vn.travelmate.adapter.in.web.validation.WriteRequestValidator;
import vn.travelmate.application.port.in.ListSavedTripsUseCase;
import vn.travelmate.application.port.in.ManageSavedTripUseCase;
import vn.travelmate.application.port.in.ManageSavedTripUseCase.UpdateTrip;
import vn.travelmate.domain.model.SavedTrip;

@RestController
@RequestMapping("/api/trips")
public class SavedTripController {
    private final ListSavedTripsUseCase trips;
    private final ManageSavedTripUseCase trip;

    public SavedTripController(ListSavedTripsUseCase trips, ManageSavedTripUseCase trip) {
        this.trips = trips;
        this.trip = trip;
    }

    @GetMapping
    public ResponseEntity<List<TripListItem>> list() {
        var result = trips.listSavedTrips().orElseThrow(SessionApiException::signInRequired);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(result.stream().map(TripListItem::from).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TripResponse> get(@PathVariable("id") long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(TripResponse.from(trip.get(id)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TripResponse> update(@PathVariable("id") long id,
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String requestHeader,
            @RequestBody TripUpdateRequest request) {
        WriteRequestValidator.requireHeader(requestHeader);
        LocalDate date = SavedTripRequestValidator.validateDate(request.date());
        var saved = trip.update(id, new UpdateTrip(request.title(), date, request.itinerary()));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(TripResponse.from(saved));
    }

    public record TripUpdateRequest(String title, String date, String itinerary) {
    }

    public record TripResponse(long id, String title, LocalDate date, String itinerary) {
        private static TripResponse from(SavedTrip trip) {
            return new TripResponse(trip.id(), trip.title(), trip.date(), trip.itinerary());
        }
    }

    public record TripListItem(long id, String title, LocalDate date, String itinerary, boolean editable, String status) {
        private static TripListItem from(SavedTrip trip) {
            return new TripListItem(trip.id(), trip.title(), trip.date(), trip.itinerary(), trip.editable(),
                    trip.status().name());
        }
    }
}
