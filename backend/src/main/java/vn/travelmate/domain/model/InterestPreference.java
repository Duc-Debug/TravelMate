package vn.travelmate.domain.model;

import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.validation.DomainGuards;

public record InterestPreference(String interest, int weight) {
    public static final int MIN_WEIGHT = 1;
    public static final int MAX_WEIGHT = 5;

    public InterestPreference {
        interest = DomainGuards.requireNonBlank(
                interest,
                "INVALID_INTEREST_GROUP",
                "Nhóm sở thích không được để trống."
        ).trim();
        if (weight < MIN_WEIGHT || weight > MAX_WEIGHT) {
            throw new DomainException(
                    "INVALID_INTEREST_WEIGHT",
                    "Trọng số sở thích phải là số nguyên từ 1 đến 5."
            );
        }
    }
}
