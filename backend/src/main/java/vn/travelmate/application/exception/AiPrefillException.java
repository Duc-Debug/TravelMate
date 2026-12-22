package vn.travelmate.application.exception;

public final class AiPrefillException extends RuntimeException {
    public enum Reason { NOT_CONFIGURED, TIMEOUT, INVALID_RESPONSE, UNAVAILABLE }

    private final Reason reason;

    public AiPrefillException(Reason reason) {
        super("Không thể phân tích yêu cầu chuyến đi. Bạn có thể tiếp tục nhập tay.");
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
