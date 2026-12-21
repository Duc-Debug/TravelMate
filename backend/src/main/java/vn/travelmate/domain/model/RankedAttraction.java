package vn.travelmate.domain.model;

import java.util.List;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.validation.DomainGuards;

public record RankedAttraction(
        AttractionDetail attraction,
        List<String> matchedInterests,
        int score
) {
    public RankedAttraction {
        attraction = DomainGuards.requireNonNull(
                attraction,
                "INVALID_RANKED_ATTRACTION",
                "Điểm tham quan xếp hạng không hợp lệ."
        );
        matchedInterests = List.copyOf(DomainGuards.requireNonNull(
                matchedInterests,
                "INVALID_MATCHED_INTERESTS",
                "Danh sách sở thích khớp không hợp lệ."
        ));
        if (score < 0) {
            throw new DomainException(
                    "INVALID_RANK_SCORE",
                    "Điểm xếp hạng không được âm."
            );
        }
    }
}
