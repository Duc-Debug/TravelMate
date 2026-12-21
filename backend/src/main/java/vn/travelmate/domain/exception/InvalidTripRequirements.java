package vn.travelmate.domain.exception;

import java.util.Map;

public final class InvalidTripRequirements extends RuntimeException {
    private final Map<String, String> fields;

    public InvalidTripRequirements(Map<String, String> fields) {
        super("Kiểm tra thông tin chuyến đi.");
        this.fields = Map.copyOf(fields);
    }

    public Map<String, String> fields() {
        return fields;
    }
}
