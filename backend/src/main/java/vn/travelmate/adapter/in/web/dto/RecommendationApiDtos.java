package vn.travelmate.adapter.in.web.dto;

import java.util.List;
import vn.travelmate.application.port.in.RankAttractionsUseCase.RankedRecommendationResult;
import vn.travelmate.domain.model.RankedAttraction;

public final class RecommendationApiDtos {
    private RecommendationApiDtos() {
    }

    public record RankRequest(String city, Integer budgetVnd, List<PreferenceInput> preferences) {
    }

    public record PreferenceInput(String interest, Integer weight) {
    }

    public record RankedAttractionResponse(
            String id,
            String name,
            String description,
            String city,
            List<String> interests,
            List<String> matchedInterests,
            String openingHours,
            int visitMinutes,
            int estimatedCostVnd,
            int score
    ) {
        public static RankedAttractionResponse from(RankedAttraction ranked) {
            var attraction = ranked.attraction();
            return new RankedAttractionResponse(
                    attraction.id(),
                    attraction.name(),
                    attraction.description(),
                    attraction.city(),
                    attraction.interests(),
                    ranked.matchedInterests(),
                    attraction.openingHours(),
                    attraction.visitMinutes(),
                    attraction.estimatedCostVnd(),
                    ranked.score()
            );
        }
    }

    public record RecommendationResponse(List<RankedAttractionResponse> items, String emptyReason) {
        public static RecommendationResponse from(RankedRecommendationResult result) {
            return new RecommendationResponse(
                    result.items().stream().map(RankedAttractionResponse::from).toList(),
                    result.emptyReason()
            );
        }
    }
}
