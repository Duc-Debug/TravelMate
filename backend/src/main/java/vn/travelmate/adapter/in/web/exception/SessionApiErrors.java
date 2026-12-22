package vn.travelmate.adapter.in.web.exception;

import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import vn.travelmate.adapter.in.web.controller.CatalogController;
import vn.travelmate.adapter.in.web.controller.ItineraryCheckController;
import vn.travelmate.adapter.in.web.controller.SavedItineraryController;
import vn.travelmate.adapter.in.web.controller.SavedTripController;
import vn.travelmate.adapter.in.web.controller.ScheduleDataController;
import vn.travelmate.adapter.in.web.controller.SessionController;
import vn.travelmate.adapter.in.web.controller.TravelerRegistrationController;
import vn.travelmate.adapter.in.web.controller.TripRequirementsController;
import vn.travelmate.adapter.in.web.controller.TripPrefillController;
import vn.travelmate.application.exception.AccessException;
import vn.travelmate.application.exception.AiPrefillException;
import vn.travelmate.application.exception.ApplicationException;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.exception.InvalidTripRequirements;

@RestControllerAdvice(assignableTypes = {
        SessionController.class, SavedTripController.class, CatalogController.class,
        ScheduleDataController.class, TravelerRegistrationController.class,
        ItineraryCheckController.class, SavedItineraryController.class, TripRequirementsController.class, TripPrefillController.class
})
public class SessionApiErrors {
    @ExceptionHandler(SessionApiException.class)
    ResponseEntity<ApiError> sessionError(SessionApiException exception) {
        return error(exception.status, exception.code, exception.getMessage(), exception.fields);
    }

    @ExceptionHandler(AiPrefillException.class)
    ResponseEntity<ApiError> aiPrefillError(AiPrefillException exception) {
        HttpStatus status = switch (exception.reason()) {
            case NOT_CONFIGURED, UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            case INVALID_RESPONSE -> HttpStatus.BAD_GATEWAY;
        };
        return error(status, "AI_PREFILL_" + exception.reason().name(), exception.getMessage(), Map.of());
    }

    @ExceptionHandler(AccessException.class)
    ResponseEntity<ApiError> accessError(AccessException exception) {
        return switch (exception.reason()) {
            case SIGN_IN_REQUIRED -> sessionError(SessionApiException.signInRequired());
            case FORBIDDEN -> error(HttpStatus.FORBIDDEN, "FORBIDDEN", "Bạn không có quyền thực hiện yêu cầu này.", Map.of());
            case NOT_FOUND -> error(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy dữ liệu yêu cầu.", Map.of());
        };
    }

    @ExceptionHandler(InvalidTripRequirements.class)
    ResponseEntity<ApiError> invalidTripRequirements(InvalidTripRequirements exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_TRIP_REQUIREMENTS", exception.getMessage(), exception.fields());
    }

    @ExceptionHandler(DomainException.class)
    ResponseEntity<ApiError> domainError(DomainException exception) {
        String field = switch (exception.code()) {
            case "INVALID_CITY_NAME", "INVALID_ATTRACTION_NAME" -> "name";
            case "INVALID_CITY_ID" -> "cityId";
            case "INVALID_ATTRACTION_INTEREST" -> "interestId";
            case "INVALID_VISIT_MINUTES" -> "visitMinutes";
            case "INVALID_ESTIMATED_COST" -> "estimatedCostVnd";
            case "INVALID_OPENING_WINDOW", "OVERLAPPING_OPENING_WINDOW" -> "windows";
            case "INVALID_DAY_OF_WEEK" -> "days";
            case "INVALID_START_POINT_NAME", "INVALID_START_POINT_ID" -> "name";
            case "INVALID_TRAVEL_MINUTES" -> "minutes";
            case "INVALID_TRAVEL_LEG" -> "legs";
            default -> null;
        };
        return error(HttpStatus.BAD_REQUEST, exception.code(), exception.getMessage(),
                field == null ? Map.of() : Map.of(field, exception.getMessage()));
    }

    @ExceptionHandler(ApplicationException.class)
    ResponseEntity<ApiError> applicationError(ApplicationException exception) {
        var status = switch (exception.code()) {
            case "SIGN_IN_REQUIRED" -> HttpStatus.UNAUTHORIZED;
            case "FORBIDDEN" -> HttpStatus.FORBIDDEN;
            case "NOT_FOUND", "ITINERARY_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "STALE_ITINERARY", "VISITS_WOULD_BE_REMOVED" -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
        return error(status, exception.code(), exception.getMessage(), Map.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> malformedRequest() {
        return error(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "Nội dung yêu cầu không hợp lệ.", Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiError> unsupportedMediaType() {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE", "Yêu cầu phải dùng JSON.", Map.of());
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String code, String message, Map<String, String> fields) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore())
                .body(new ApiError(status.value(), code, message, fields));
    }

    public record ApiError(int status, String code, String message, Map<String, String> fields) {
    }
}
