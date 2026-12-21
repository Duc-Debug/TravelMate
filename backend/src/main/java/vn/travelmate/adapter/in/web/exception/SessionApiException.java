package vn.travelmate.adapter.in.web.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;

public final class SessionApiException extends RuntimeException {
    final HttpStatus status;
    final String code;
    final Map<String, String> fields;

    private SessionApiException(HttpStatus status, String code, String message, Map<String, String> fields) {
        super(message);
        this.status = status;
        this.code = code;
        this.fields = fields;
    }

    public static SessionApiException invalidField(String field, String message) {
        return new SessionApiException(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "Kiểm tra thông tin đăng nhập.",
                Map.of(field, message));
    }

    public static SessionApiException invalidRegistrationField(String field, String message) {
        return new SessionApiException(HttpStatus.BAD_REQUEST, "INVALID_INPUT", "Kiểm tra thông tin đăng ký.",
                Map.of(field, message));
    }

    public static SessionApiException emailAlreadyRegistered() {
        return new SessionApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "Email này đã được đăng ký.",
                Map.of("email", "Bạn có thể đăng nhập hoặc dùng địa chỉ email khác."));
    }

    public static SessionApiException alreadySignedIn() {
        return new SessionApiException(HttpStatus.CONFLICT, "ALREADY_SIGNED_IN",
                "Đăng xuất trước khi đăng ký tài khoản mới.", Map.of());
    }

    public static SessionApiException registrationRequestRejected() {
        return new SessionApiException(HttpStatus.FORBIDDEN, "REQUEST_REJECTED",
                "Yêu cầu đăng ký không hợp lệ.", Map.of());
    }

    public static SessionApiException invalidCredentials() {
        return new SessionApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Email hoặc mật khẩu không đúng.", Map.of());
    }

    public static SessionApiException signInRequired() {
        return new SessionApiException(HttpStatus.UNAUTHORIZED, "SIGN_IN_REQUIRED",
                "Vui lòng đăng nhập để tiếp tục.", Map.of());
    }

    public static SessionApiException invalidTripDate() {
        return new SessionApiException(HttpStatus.BAD_REQUEST, "INVALID_TRIP_DATE",
                "Ngày chuyến đi không hợp lệ.", Map.of("date", "Nhập ngày hợp lệ theo định dạng YYYY-MM-DD."));
    }

    public static SessionApiException writeRequestRejected() {
        return new SessionApiException(HttpStatus.FORBIDDEN, "REQUEST_REJECTED",
                "Yêu cầu cập nhật không hợp lệ.", Map.of());
    }

    public static SessionApiException csrfRejected() {
        return new SessionApiException(HttpStatus.FORBIDDEN, "REQUEST_REJECTED",
                "Yêu cầu thay đổi phiên không hợp lệ.", Map.of());
    }
}
