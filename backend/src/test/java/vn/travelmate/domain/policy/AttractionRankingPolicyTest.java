package vn.travelmate.domain.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.model.AttractionDetail;
import vn.travelmate.domain.model.InterestPreference;
import vn.travelmate.domain.model.RecommendationRequest;

class AttractionRankingPolicyTest {
    private final AttractionRankingPolicy policy = new AttractionRankingPolicy();

    @Test
    void ranksLowerCostFirstWhenScoresTie() {
        var expensive = attraction("a-exp", "Bảo tàng A", "Đà Nẵng", List.of("Văn hóa"), 30, 20000, true);
        var cheaper = attraction("b-cheap", "Bảo tàng B", "Đà Nẵng", List.of("Văn hóa"), 30, 10000, true);
        var request = new RecommendationRequest(
                "Đà Nẵng",
                50000,
                List.of(new InterestPreference("Văn hóa", 4))
        );

        var ranked = policy.rank(List.of(expensive, cheaper), request);

        assertEquals(List.of("b-cheap", "a-exp"), ranked.stream().map(item -> item.attraction().id()).toList());
        assertEquals(List.of("Văn hóa"), ranked.getFirst().matchedInterests());
        assertEquals(4, ranked.getFirst().score());
    }

    @Test
    void breaksScoreAndCostTiesByAscendingIdDeterministically() {
        var second = attraction("B", "Điểm B", "Đà Nẵng", List.of("Văn hóa"), 45, 20000, true);
        var first = attraction("A", "Điểm A", "Đà Nẵng", List.of("Văn hóa"), 45, 20000, true);
        var request = new RecommendationRequest(
                "Đà Nẵng",
                50000,
                List.of(new InterestPreference("Văn hóa", 3))
        );

        var firstRun = policy.rank(List.of(second, first), request);
        var secondRun = policy.rank(List.of(second, first), request);

        assertEquals(List.of("A", "B"), firstRun.stream().map(item -> item.attraction().id()).toList());
        assertEquals(firstRun, secondRun);
    }

    @Test
    void movesBeachAheadOfSamePriceCultureWhenBeachWeightIsHigher() {
        var culture = attraction("culture-1", "Bảo tàng Chăm", "Đà Nẵng", List.of("Văn hóa"), 60, 50000, true);
        var beach = attraction("beach-1", "Bãi biển Mỹ Khê", "Đà Nẵng", List.of("Biển"), 60, 50000, true);
        var request = new RecommendationRequest(
                "Đà Nẵng",
                100000,
                List.of(
                        new InterestPreference("Biển", 5),
                        new InterestPreference("Văn hóa", 2)
                )
        );

        var ranked = policy.rank(List.of(culture, beach), request);

        assertEquals(List.of("beach-1", "culture-1"), ranked.stream().map(item -> item.attraction().id()).toList());
        assertEquals(5, ranked.get(0).score());
        assertEquals(2, ranked.get(1).score());
    }

    @Test
    void excludesInactiveWrongCityAndOverBudgetAttractions() {
        var inactive = attraction("inactive", "Điểm ngừng", "Đà Nẵng", List.of("Biển"), 60, 0, false);
        var otherCity = attraction("hue", "Đại Nội", "Huế", List.of("Biển"), 60, 0, true);
        var overBudget = attraction("costly", "Công viên", "Đà Nẵng", List.of("Biển"), 60, 50001, true);
        var request = new RecommendationRequest(
                "Đà Nẵng",
                50000,
                List.of(new InterestPreference("Biển", 5))
        );

        var ranked = policy.rank(List.of(inactive, otherCity, overBudget), request);

        assertTrue(ranked.isEmpty());
    }

    @Test
    void acceptsZeroBudgetAndCountsDuplicateInterestLabelsOnce() {
        var free = attraction("free-1", "Biển miễn phí", "Đà Nẵng", List.of("Biển", "biển "), 60, 0, true);
        var request = new RecommendationRequest(
                "Đà Nẵng",
                0,
                List.of(new InterestPreference("Biển", 4))
        );

        var ranked = policy.rank(List.of(free), request);

        assertEquals(1, ranked.size());
        assertEquals(4, ranked.getFirst().score());
        assertEquals(List.of("Biển"), ranked.getFirst().matchedInterests());
    }

    @Test
    void rejectsInvalidPreferenceWeightsAndEmptyPreferences() {
        assertThrows(DomainException.class, () -> new InterestPreference("Biển", 0));
        assertThrows(DomainException.class, () -> new InterestPreference("Biển", 6));
        assertThrows(DomainException.class, () -> new RecommendationRequest("Đà Nẵng", 100000, List.of()));
        assertThrows(DomainException.class, () -> new RecommendationRequest(
                "",
                100000,
                List.of(new InterestPreference("Biển", 3))
        ));
        assertThrows(DomainException.class, () -> new RecommendationRequest(
                null,
                100000,
                List.of(new InterestPreference("Biển", 3))
        ));
        assertThrows(DomainException.class, () -> new RecommendationRequest(
                "Đà Nẵng",
                -1,
                List.of(new InterestPreference("Biển", 3))
        ));
    }

    private static AttractionDetail attraction(
            String id,
            String name,
            String city,
            List<String> interests,
            int visitMinutes,
            int costVnd,
            boolean active
    ) {
        return new AttractionDetail(
                id,
                name,
                "Mô tả " + name,
                city,
                interests,
                "08:00–17:00",
                visitMinutes,
                costVnd,
                active
        );
    }
}
