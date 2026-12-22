package vn.travelmate.adapter.in.web.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.adapter.in.web.validation.WriteRequestValidator;
import vn.travelmate.application.port.in.PrefillTripRequirementsUseCase;
import vn.travelmate.domain.model.TripPrefillProposal;

@RestController
public class TripPrefillController {
    private final PrefillTripRequirementsUseCase prefill;

    public TripPrefillController(PrefillTripRequirementsUseCase prefill) {
        this.prefill = prefill;
    }

    @PostMapping(path = "/api/trip-requirements/prefill", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProposalResponse> prefill(@RequestHeader(name = WriteRequestValidator.HEADER, required = false) String header,
                                                       @RequestBody Request request) {
        WriteRequestValidator.requireHeader(header);
        if (request == null || request.description() == null || request.description().isBlank() || request.description().length() > 4000) {
            throw SessionApiException.invalidField("description", "Nhập mô tả chuyến đi từ 1 đến 4000 ký tự.");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ProposalResponse.from(prefill.prefill(request.description().strip())));
    }

    public record Request(String description) {}

    public record ProposalResponse(String cityId, String startDate, String endDate, Long budgetVnd,
                                   List<DayResponse> days, List<InterestResponse> interests,
                                   Map<String, String> issues) {
        static ProposalResponse from(TripPrefillProposal proposal) {
            return new ProposalResponse(proposal.cityId(), text(proposal.startDate()), text(proposal.endDate()), proposal.budgetVnd(),
                    proposal.days().stream().map(day -> new DayResponse(text(day.date()), day.departurePointId(),
                            text(day.startTime()), text(day.endTime()))).toList(),
                    proposal.interests().stream().map(interest -> new InterestResponse(interest.id(), interest.weight())).toList(),
                    proposal.issues());
        }
    }

    public record DayResponse(String date, String departurePointId, String startTime, String endTime) {}

    public record InterestResponse(String id, Integer weight) {}

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}
