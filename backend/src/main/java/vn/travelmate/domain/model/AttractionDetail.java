package vn.travelmate.domain.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.validation.DomainGuards;

public record AttractionDetail(
        String id,
        String name,
        String description,
        String city,
        List<String> interests,
        String openingHours,
        int visitMinutes,
        int estimatedCostVnd,
        boolean active
) {
    public AttractionDetail {
        id = DomainGuards.requireNonBlank(id, "INVALID_ATTRACTION_ID", "Mã điểm tham quan không được để trống.").trim();
        name = DomainGuards.requireNonBlank(name, "INVALID_ATTRACTION_NAME", "Tên điểm tham quan không được để trống.").trim();
        description = DomainGuards.requireNonNull(description, "INVALID_ATTRACTION_DESCRIPTION", "Mô tả điểm tham quan không hợp lệ.").trim();
        city = DomainGuards.requireNonBlank(city, "INVALID_CITY", "Thành phố không được để trống.").trim();
        openingHours = DomainGuards.requireNonBlank(openingHours, "INVALID_OPENING_HOURS", "Giờ mở cửa không được để trống.").trim();
        visitMinutes = DomainGuards.requirePositive(visitMinutes, "INVALID_VISIT_MINUTES", "Thời lượng tham quan phải lớn hơn 0.");
        if (estimatedCostVnd < 0) {
            throw new DomainException("INVALID_ESTIMATED_COST", "Chi phí dự kiến không được âm.");
        }
        DomainGuards.requireNonNull(interests, "INVALID_ATTRACTION_INTEREST", "Điểm tham quan phải có ít nhất một nhóm sở thích.");
        if (interests.isEmpty()) {
            throw new DomainException("INVALID_ATTRACTION_INTEREST", "Điểm tham quan phải có ít nhất một nhóm sở thích.");
        }
        var normalized = new ArrayList<String>();
        var seen = new HashSet<String>();
        for (var interest : interests) {
            var trimmed = DomainGuards.requireNonBlank(interest, "INVALID_ATTRACTION_INTEREST", "Nhóm sở thích không được để trống.").trim();
            if (seen.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        interests = List.copyOf(normalized);
    }
}
