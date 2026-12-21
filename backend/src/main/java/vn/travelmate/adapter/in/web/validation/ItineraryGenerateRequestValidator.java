package vn.travelmate.adapter.in.web.validation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import vn.travelmate.adapter.in.web.dto.ItineraryCheckRequest;
import vn.travelmate.adapter.in.web.dto.ItineraryGenerateRequest;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.ItineraryCheck;

public final class ItineraryGenerateRequestValidator {
    private final ItineraryCheckRequestValidator checkValidator = new ItineraryCheckRequestValidator();

    public ValidatedGenerateInput validate(ItineraryGenerateRequest request) {
        if (request == null || request.rankedAttractionIds() == null) {
            throw invalidInput();
        }
        ItineraryCheck rules = checkValidator.validate(new ItineraryCheckRequest(request.fixture(), List.of()));
        Set<String> seen = new HashSet<>();
        for (String id : request.rankedAttractionIds()) {
            if (id == null || id.isBlank() || !rules.attractions().containsKey(id) || !seen.add(id)) {
                throw invalidInput();
            }
        }
        return new ValidatedGenerateInput(rules, List.copyOf(request.rankedAttractionIds()));
    }

    private static DomainException invalidInput() {
        return new DomainException("INVALID_INPUT", "Dữ liệu sinh lịch không hợp lệ.");
    }

    public record ValidatedGenerateInput(ItineraryCheck rules, List<String> rankedAttractionIds) {}
}
