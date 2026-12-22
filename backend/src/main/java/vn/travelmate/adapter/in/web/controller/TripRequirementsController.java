package vn.travelmate.adapter.in.web.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.dto.TripRequirementsRequest;
import vn.travelmate.adapter.in.web.controller.ItineraryCheckController.ViolationResponse;
import vn.travelmate.adapter.in.web.validation.TripRequirementsRequestValidator;
import vn.travelmate.adapter.in.web.validation.WriteRequestValidator;
import vn.travelmate.application.port.in.TripRequirementsUseCase;
import vn.travelmate.domain.model.SavedTripRequirements;
import vn.travelmate.domain.model.SavedTripRequirements.Summary;
import vn.travelmate.domain.model.TripPlanningOptions;

@RestController
@RequestMapping("/api/trip-requirements")
public class TripRequirementsController {
    private final TripRequirementsUseCase trips;

    public TripRequirementsController(TripRequirementsUseCase trips) {
        this.trips = trips;
    }

    @GetMapping("/options")
    public ResponseEntity<TripPlanningOptions> options() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trips.options());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CreatedTrip> create(
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String requestHeader,
            @RequestBody TripRequirementsRequest request) {
        WriteRequestValidator.requireHeader(requestHeader);
        long id = trips.create(TripRequirementsRequestValidator.validate(request));
        return ResponseEntity.created(URI.create("/api/trip-requirements/" + id))
                .cacheControl(CacheControl.noStore()).body(new CreatedTrip(id));
    }

    @GetMapping
    public ResponseEntity<List<Summary>> list() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trips.list());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TripDetails> get(@PathVariable("id") long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(TripDetails.from(trips.get(id)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UpdatedTrip> update(@PathVariable("id") long id,
            @RequestHeader(name = WriteRequestValidator.HEADER, required = false) String requestHeader,
            @RequestBody UpdateRequest request) {
        WriteRequestValidator.requireHeader(requestHeader);
        if (request.requirements() == null) {
            throw new vn.travelmate.domain.exception.InvalidTripRequirements(
                    Map.of("requirements", "Nhập yêu cầu chuyến đi."));
        }
        var requirements = TripRequirementsRequestValidator.validate(request.requirements());
        var result = trips.update(id, request.revision(), requirements, Boolean.TRUE.equals(request.allowVisitRemoval()));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new UpdatedTrip(
                TripDetails.from(result.trip()), result.violations().stream().map(ViolationResponse::from).toList()));
    }

    public record UpdateRequest(Long revision, TripRequirementsRequest requirements, Boolean allowVisitRemoval) {}

    public record UpdatedTrip(TripDetails trip, List<ViolationResponse> violations) {}

    public record CreatedTrip(long id) {
    }

    public record TripDetails(long id, String cityId, String cityName, LocalDate startDate, LocalDate endDate,
                              long budgetVnd, Map<String, Integer> interests, List<TripDay> days,
                              Long itineraryId, Long itineraryRevision) {
        static TripDetails from(SavedTripRequirements saved) {
            var requirements = saved.requirements();
            var days = requirements.days().stream().map(day -> new TripDay(day.date(), day.departurePointId(),
                    saved.departurePointNames().get(day.departurePointId()), day.startTime().toString(),
                    day.endTime().toString())).toList();
            return new TripDetails(saved.id(), requirements.cityId(), saved.cityName(), requirements.startDate(),
                    requirements.endDate(), requirements.budgetVnd(), requirements.interests(), days,
                    saved.itineraryId(), saved.itineraryRevision());
        }
    }

    public record TripDay(LocalDate date, String departurePointId, String departurePointName,
                          String startTime, String endTime) {
    }
}
