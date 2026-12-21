package vn.travelmate.adapter.in.web.validation;

import java.util.Locale;
import java.util.regex.Pattern;
import vn.travelmate.adapter.in.web.exception.SessionApiException;

public final class CredentialsRequestValidator {
    public static final String REQUEST_HEADER = "X-TravelMate-Request";
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

    private CredentialsRequestValidator() {
    }

    public static void requireSessionHeader(String value) {
        if (!"1".equals(value)) {
            throw SessionApiException.csrfRejected();
        }
    }

    public static void requireRegistrationHeader(String value) {
        if (!"1".equals(value)) {
            throw SessionApiException.registrationRequestRejected();
        }
    }

    public static String normalizeAndValidateEmail(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        if (!validEmail(email)) {
            throw SessionApiException.invalidField("email", "Nhập địa chỉ email hợp lệ.");
        }
        return email;
    }

    public static String validatePassword(String password) {
        if (!validPassword(password)) {
            throw SessionApiException.invalidField("password", "Nhập mật khẩu từ 1 đến 256 ký tự.");
        }
        return password;
    }

    public static String validateRegistrationEmail(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        if (!validEmail(email)) {
            throw SessionApiException.invalidRegistrationField("email", "Nhập địa chỉ email hợp lệ.");
        }
        return email;
    }

    public static String validateRegistrationPassword(String password) {
        if (!validPassword(password) || password.isBlank()) {
            throw SessionApiException.invalidRegistrationField("password", "Nhập mật khẩu từ 1 đến 256 ký tự và có ít nhất một ký tự ngoài khoảng trắng.");
        }
        return password;
    }

    private static String normalizeEmail(String rawEmail) {
        return rawEmail == null ? "" : rawEmail.strip().toLowerCase(Locale.ROOT);
    }

    private static boolean validEmail(String email) {
        return email.length() <= 254 && EMAIL.matcher(email).matches();
    }

    private static boolean validPassword(String password) {
        return password != null && !password.isEmpty() && password.length() <= 256;
    }
}
