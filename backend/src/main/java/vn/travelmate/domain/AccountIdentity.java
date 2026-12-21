package vn.travelmate.domain;

public record AccountIdentity(String email, Role role) {
    public enum Role {
        TRAVELER, ADMINISTRATOR
    }
}
