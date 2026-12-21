package vn.travelmate.adapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.travelmate.adapter.out.memory.InMemoryRecommendationSource;
import vn.travelmate.application.port.in.RankAttractionsUseCase;
import vn.travelmate.application.port.out.AttractionCatalog;
import vn.travelmate.application.port.out.RecommendationAttractionSource;
import vn.travelmate.application.service.RankAttractionsService;
import vn.travelmate.domain.policy.AttractionRankingPolicy;

@Configuration
public class RecommendationConfiguration {
    @Bean
    RecommendationAttractionSource recommendationAttractionSource(AttractionCatalog catalog) {
        return new InMemoryRecommendationSource(catalog);
    }

    @Bean
    AttractionRankingPolicy attractionRankingPolicy() {
        return new AttractionRankingPolicy();
    }

    @Bean
    RankAttractionsUseCase rankAttractionsUseCase(
            RecommendationAttractionSource source,
            AttractionRankingPolicy policy
    ) {
        return new RankAttractionsService(source, policy);
    }
}
