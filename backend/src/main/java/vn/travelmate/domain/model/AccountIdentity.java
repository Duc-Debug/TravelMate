package vn.travelmate.domain.model;

import vn.travelmate.domain.validation.DomainGuards;

public record AccountIdentity(String email, Role role) {
    public AccountIdentity {
        email = DomainGuards.requireNonBlank(email, "INVALID_ACCOUNT_EMAIL", "Email tài khoản không được để trống.");
        role = DomainGuards.requireNonNull(role, "INVALID_ACCOUNT_ROLE", "Vai trò tài khoản không hợp lệ.");
    }

    public boolean canManageCatalog() {
        return role == Role.ADMINISTRATOR;
    }

    public enum Role {
        TRAVELER, ADMINISTRATOR
    }
}
