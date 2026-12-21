package vn.travelmate.domain.validation;

import java.util.Objects;
import vn.travelmate.domain.exception.DomainException;

public final class DomainGuards {
    private DomainGuards() {
    }

    public static <T> T requireNonNull(T value, String code, String message) {
        if (Objects.isNull(value)) {
            throw new DomainException(code, message);
        }
        return value;
    }

    public static String requireNonBlank(String value, String code, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainException(code, message);
        }
        return value;
    }

    public static String requireMaxLength(String value, int maxLength, String code, String message) {
        if (value != null && value.length() > maxLength) {
            throw new DomainException(code, message);
        }
        return value;
    }

    public static int requirePositive(int value, String code, String message) {
        if (value <= 0) {
            throw new DomainException(code, message);
        }
        return value;
    }
}
