package vn.travelmate.domain;

public record Destination(String id, String name, boolean active) {
    public Destination {
        name = requireText(name, "Destination name");
    }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank() || value.strip().length() > 200) {
            throw new IllegalArgumentException(field + " must contain 1 to 200 characters.");
        }
        return value.strip();
    }
}
