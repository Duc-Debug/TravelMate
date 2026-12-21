package vn.travelmate.domain.model;

import vn.travelmate.domain.validation.DomainGuards;

public record Interest(String id, String name) {
    public Interest {
        DomainGuards.requireNonBlank(id, "INVALID_ATTRACTION_INTEREST", "Hãy chọn nhóm sở thích.");
        DomainGuards.requireNonBlank(name, "INVALID_ATTRACTION_INTEREST", "Tên nhóm không được để trống.");
    }
}
