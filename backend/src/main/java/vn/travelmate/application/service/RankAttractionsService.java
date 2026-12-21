package vn.travelmate.application.service;

import java.util.List;
import java.util.Locale;
import vn.travelmate.application.port.in.RankAttractionsUseCase;
import vn.travelmate.application.port.out.RecommendationAttractionSource;
import vn.travelmate.domain.model.AttractionDetail;
import vn.travelmate.domain.model.RecommendationRequest;
import vn.travelmate.domain.policy.AttractionRankingPolicy;

public final class RankAttractionsService implements RankAttractionsUseCase {
    private static final String EMPTY_NO_ACTIVE = "Hiện chưa có điểm tham quan đang hoạt động.";
    private static final String EMPTY_NO_CITY_MATCH = "Không có điểm tham quan đang hoạt động tại thành phố đã chọn.";
    private static final String EMPTY_OVER_BUDGET = "Không có điểm tham quan nào nằm trong ngân sách hiện tại.";

    private final RecommendationAttractionSource source;
    private final AttractionRankingPolicy policy;

    public RankAttractionsService(RecommendationAttractionSource source, AttractionRankingPolicy policy) {
        this.source = source;
        this.policy = policy;
    }

    @Override
    public RankedRecommendationResult rank(RecommendationRequest request) {
        var allAttractions = source.findAll();
        var ranked = policy.rank(allAttractions, request);
        if (!ranked.isEmpty()) {
            return new RankedRecommendationResult(ranked, null);
        }
        return new RankedRecommendationResult(List.of(), resolveEmptyReason(allAttractions, request));
    }

    private static String resolveEmptyReason(List<AttractionDetail> attractions, RecommendationRequest request) {
        var active = attractions.stream().filter(AttractionDetail::active).toList();
        if (active.isEmpty()) {
            return EMPTY_NO_ACTIVE;
        }
        if (request.city() != null) {
            var targetCity = request.city().trim().toLowerCase(Locale.ROOT);
            var inCity = active.stream()
                    .filter(attraction -> attraction.city().trim().toLowerCase(Locale.ROOT).equals(targetCity))
                    .toList();
            if (inCity.isEmpty()) {
                return EMPTY_NO_CITY_MATCH;
            }
        }
        return EMPTY_OVER_BUDGET;
    }
}
