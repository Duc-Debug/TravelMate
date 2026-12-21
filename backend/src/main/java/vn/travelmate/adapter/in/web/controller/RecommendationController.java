package vn.travelmate.adapter.in.web.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.adapter.in.web.dto.RecommendationApiDtos.RankRequest;
import vn.travelmate.adapter.in.web.dto.RecommendationApiDtos.RecommendationResponse;
import vn.travelmate.adapter.in.web.validation.RecommendationRequestValidator;
import vn.travelmate.application.port.in.RankAttractionsUseCase;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    private final RankAttractionsUseCase rankAttractions;

    public RecommendationController(RankAttractionsUseCase rankAttractions) {
        this.rankAttractions = rankAttractions;
    }

    @PostMapping
    public ResponseEntity<RecommendationResponse> rank(@RequestBody RankRequest request) {
        var domainRequest = RecommendationRequestValidator.toDomain(request);
        var result = rankAttractions.rank(domainRequest);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(RecommendationResponse.from(result));
    }
}
