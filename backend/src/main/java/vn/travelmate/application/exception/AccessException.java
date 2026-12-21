package vn.travelmate.application.exception;

public final class AccessException extends RuntimeException {
    private final Reason reason;

    public AccessException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    public enum Reason {
        SIGN_IN_REQUIRED, FORBIDDEN, NOT_FOUND
    }
}
