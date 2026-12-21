package vn.travelmate.adapter.in.web.validation;

import vn.travelmate.adapter.in.web.exception.SessionApiException;

public final class WriteRequestValidator {
    public static final String HEADER = "X-TravelMate-Request";

    private WriteRequestValidator() {
    }

    public static void requireHeader(String value) {
        if (!"1".equals(value)) {
            throw SessionApiException.writeRequestRejected();
        }
    }
}
