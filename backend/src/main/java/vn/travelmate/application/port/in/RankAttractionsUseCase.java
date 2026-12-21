package vn.travelmate.application.port.in;

import java.util.List;
import vn.travelmate.domain.model.RankedAttraction;
import vn.travelmate.domain.model.RecommendationRequest;

public interface RankAttractionsUseCase {
    RankedRecommendationResult rank(RecommendationRequest request);

    record RankedRecommendationResult(List<RankedAttraction> items, String emptyReason) {
        public RankedRecommendationResult {
            items = List.copyOf(items);
        }
    }
}
