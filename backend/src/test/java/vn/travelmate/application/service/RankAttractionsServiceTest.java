package vn.travelmate.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.travelmate.domain.model.AttractionDetail;
import vn.travelmate.domain.model.InterestPreference;
import vn.travelmate.domain.model.RecommendationRequest;
import vn.travelmate.domain.policy.AttractionRankingPolicy;

class RankAttractionsServiceTest {
    private final AttractionRankingPolicy policy = new AttractionRankingPolicy();

    @Test
    void returnsNoActiveReasonWhenCatalogHasOnlyInactiveAttractions() {
        var service = new RankAttractionsService(
                () -> List.of(detail("a", "Đà Nẵng", List.of("Biển"), 0, false)),
                policy
        );
        var result = service.rank(request("Đà Nẵng", 100000, "Biển", 4));

        assertTrue(result.items().isEmpty());
        assertEquals("Hiện chưa có điểm tham quan đang hoạt động.", result.emptyReason());
    }

    @Test
    void returnsNoCityMatchReasonWhenSelectedCityHasNoActiveAttractions() {
        var service = new RankAttractionsService(
                () -> List.of(detail("a", "Đà Nẵng", List.of("Biển"), 0, true)),
                policy
        );
        var result = service.rank(request("Huế", 100000, "Biển", 4));

        assertTrue(result.items().isEmpty());
        assertEquals("Không có điểm tham quan đang hoạt động tại thành phố đã chọn.", result.emptyReason());
    }

    @Test
    void returnsOverBudgetReasonWhenAllActiveAttractionsExceedBudget() {
        var service = new RankAttractionsService(
                () -> List.of(detail("a", "Đà Nẵng", List.of("Văn hóa"), 60000, true)),
                policy
        );
        var result = service.rank(request("Đà Nẵng", 50000, "Văn hóa", 5));

        assertTrue(result.items().isEmpty());
        assertEquals("Không có điểm tham quan nào nằm trong ngân sách hiện tại.", result.emptyReason());
    }

    @Test
    void returnsNullEmptyReasonWhenMatchesExist() {
        var service = new RankAttractionsService(
                () -> List.of(detail("a", "Đà Nẵng", List.of("Văn hóa"), 30000, true)),
                policy
        );
        var result = service.rank(request("Đà Nẵng", 50000, "Văn hóa", 3));

        assertEquals(1, result.items().size());
        assertNull(result.emptyReason());
    }

    private static RecommendationRequest request(String city, int budgetVnd, String interest, int weight) {
        return new RecommendationRequest(city, budgetVnd, List.of(new InterestPreference(interest, weight)));
    }

    private static AttractionDetail detail(
            String id,
            String city,
            List<String> interests,
            int costVnd,
            boolean active
    ) {
        return new AttractionDetail(id, "Điểm " + id, "Mô tả", city, interests, "08:00–17:00", 60, costVnd, active);
    }
}
