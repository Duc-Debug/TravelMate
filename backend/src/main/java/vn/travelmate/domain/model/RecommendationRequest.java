package vn.travelmate.domain.model;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.validation.DomainGuards;

public record RecommendationRequest(
        String city,
        int budgetVnd,
        List<InterestPreference> preferences
) {
    public RecommendationRequest {
        city = city == null || city.isBlank() ? null : city.trim();
        if (budgetVnd < 0) {
            throw new DomainException(
                    "INVALID_BUDGET",
                    "Ngân sách chuyến đi không được âm."
            );
        }
        DomainGuards.requireNonNull(
                preferences,
                "MISSING_PREFERENCES",
                "Vui lòng chọn ít nhất một nhóm sở thích."
        );
        if (preferences.isEmpty()) {
            throw new DomainException(
                    "MISSING_PREFERENCES",
                    "Vui lòng chọn ít nhất một nhóm sở thích."
            );
        }
        var seen = new HashSet<String>();
        for (var preference : preferences) {
            DomainGuards.requireNonNull(
                    preference,
                    "INVALID_PREFERENCE",
                    "Sở thích không hợp lệ."
            );
            var key = preference.interest().toLowerCase(Locale.ROOT);
            if (!seen.add(key)) {
                throw new DomainException(
                        "DUPLICATE_INTEREST_GROUP",
                        "Nhóm sở thích bị trùng lặp: " + preference.interest()
                );
            }
        }
        preferences = List.copyOf(preferences);
    }
}
