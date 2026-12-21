package vn.travelmate.adapter.in.web.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;

public final class RecommendationApiException extends RuntimeException {
    final HttpStatus status;
    final String code;
    final Map<String, String> fields;

    private RecommendationApiException(HttpStatus status, String code, String message, Map<String, String> fields) {
        super(message);
        this.status = status;
        this.code = code;
        this.fields = Map.copyOf(fields);
    }

    public static RecommendationApiException invalidInput(String message, Map<String, String> fields) {
        return new RecommendationApiException(HttpStatus.BAD_REQUEST, "INVALID_INPUT", message, fields);
    }
}
