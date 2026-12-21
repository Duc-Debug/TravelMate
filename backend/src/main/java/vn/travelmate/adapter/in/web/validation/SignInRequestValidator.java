package vn.travelmate.adapter.in.web.validation;

import java.util.Locale;
import java.util.regex.Pattern;
import vn.travelmate.adapter.in.web.exception.SessionApiException;

public final class SignInRequestValidator {
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

    private SignInRequestValidator() {
    }

    public static void requireRequestHeader(String value) {
        if (!"1".equals(value)) {
            throw SessionApiException.csrfRejected();
        }
    }

    public static String normalizeAndValidateEmail(String rawEmail) {
        String email = rawEmail == null ? "" : rawEmail.strip().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
            throw SessionApiException.invalidField("email", "Nhập địa chỉ email hợp lệ.");
        }
        return email;
    }

    public static String validatePassword(String password) {
        if (password == null || password.isEmpty() || password.length() > 256) {
            throw SessionApiException.invalidField("password", "Nhập mật khẩu từ 1 đến 256 ký tự.");
        }
        return password;
    }
}
