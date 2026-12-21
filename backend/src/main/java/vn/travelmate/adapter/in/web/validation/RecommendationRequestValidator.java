package vn.travelmate.adapter.in.web.validation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import vn.travelmate.adapter.in.web.dto.RecommendationApiDtos.RankRequest;
import vn.travelmate.adapter.in.web.exception.RecommendationApiException;
import vn.travelmate.domain.model.InterestPreference;
import vn.travelmate.domain.model.RecommendationRequest;

public final class RecommendationRequestValidator {
    private RecommendationRequestValidator() {
    }

    public static RecommendationRequest toDomain(RankRequest request) {
        if (request == null) {
            throw RecommendationApiException.invalidInput(
                    "Vui lòng nhập thông tin gợi ý điểm tham quan.",
                    java.util.Map.of()
            );
        }

        var fields = new LinkedHashMap<String, String>();
        if (request.city() == null || request.city().isBlank()) {
            fields.put("city", "Thành phố không được để trống.");
        }
        if (request.budgetVnd() == null) {
            fields.put("budgetVnd", "Ngân sách không được để trống.");
        } else if (request.budgetVnd() < 0) {
            fields.put("budgetVnd", "Ngân sách chuyến đi không được âm.");
        }

        var preferences = new ArrayList<InterestPreference>();
        if (request.preferences() == null || request.preferences().isEmpty()) {
            fields.put("preferences", "Vui lòng chọn ít nhất một nhóm sở thích.");
        } else {
            var seen = new HashSet<String>();
            for (int index = 0; index < request.preferences().size(); index++) {
                var item = request.preferences().get(index);
                if (item == null || item.interest() == null || item.interest().isBlank()) {
                    fields.put("preferences[" + index + "].interest", "Nhóm sở thích không được để trống.");
                    continue;
                }
                var trimmed = item.interest().trim();
                var key = trimmed.toLowerCase(Locale.ROOT);
                if (!seen.add(key)) {
                    fields.put("preferences[" + index + "].interest", "Nhóm sở thích bị trùng lặp.");
                    continue;
                }
                if (item.weight() == null
                        || item.weight() < InterestPreference.MIN_WEIGHT
                        || item.weight() > InterestPreference.MAX_WEIGHT) {
                    fields.put("preferences[" + index + "].weight", "Trọng số sở thích phải từ 1 đến 5.");
                    continue;
                }
                preferences.add(new InterestPreference(trimmed, item.weight()));
            }
        }

        if (!fields.isEmpty()) {
            throw RecommendationApiException.invalidInput("Kiểm tra thông tin lọc và xếp hạng.", fields);
        }

        return new RecommendationRequest(request.city(), request.budgetVnd(), preferences);
    }
}
