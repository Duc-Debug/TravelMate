package vn.travelmate.domain.policy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import vn.travelmate.domain.model.AttractionDetail;
import vn.travelmate.domain.model.InterestPreference;
import vn.travelmate.domain.model.RankedAttraction;
import vn.travelmate.domain.model.RecommendationRequest;
import vn.travelmate.domain.validation.DomainGuards;

public final class AttractionRankingPolicy {
    private static final Comparator<RankedAttraction> RANK_ORDER = Comparator
            .comparingInt(RankedAttraction::score).reversed()
            .thenComparingInt(item -> item.attraction().estimatedCostVnd())
            .thenComparing(item -> item.attraction().id());

    public List<RankedAttraction> rank(
            List<AttractionDetail> attractions,
            RecommendationRequest request
    ) {
        DomainGuards.requireNonNull(attractions, "INVALID_ATTRACTIONS", "Danh sách điểm tham quan không hợp lệ.");
        DomainGuards.requireNonNull(request, "INVALID_RECOMMENDATION_REQUEST", "Yêu cầu gợi ý không hợp lệ.");

        var weightsByInterest = toWeightMap(request.preferences());
        var targetCity = request.city() == null ? null : normalize(request.city());

        return attractions.stream()
                .filter(attraction -> isEligible(attraction, targetCity, request.budgetVnd()))
                .map(attraction -> scoreAttraction(attraction, weightsByInterest))
                .sorted(RANK_ORDER)
                .toList();
    }

    private static Map<String, Integer> toWeightMap(List<InterestPreference> preferences) {
        var weights = new HashMap<String, Integer>();
        for (var preference : preferences) {
            weights.put(normalize(preference.interest()), preference.weight());
        }
        return weights;
    }

    private static boolean isEligible(AttractionDetail attraction, String targetCity, int budgetVnd) {
        if (!attraction.active()) {
            return false;
        }
        if (targetCity != null && !normalize(attraction.city()).equals(targetCity)) {
            return false;
        }
        return attraction.estimatedCostVnd() <= budgetVnd;
    }

    private static RankedAttraction scoreAttraction(
            AttractionDetail attraction,
            Map<String, Integer> weightsByInterest
    ) {
        var matched = new ArrayList<String>();
        var score = 0;
        for (var interest : attraction.interests()) {
            var weight = weightsByInterest.get(normalize(interest));
            if (weight != null) {
                matched.add(interest);
                score += weight;
            }
        }
        return new RankedAttraction(attraction, matched, score);
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
