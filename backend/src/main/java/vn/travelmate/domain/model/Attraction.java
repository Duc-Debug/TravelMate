package vn.travelmate.domain.model;

import vn.travelmate.domain.validation.DomainGuards;

public record Attraction(
        String id,
        String name,
        Interest interest,
        int visitMinutes,
        int estimatedCostVnd,
        String cityId
) {
    public String visitSnapshot() {
        return name + " · " + estimatedCostVnd + " VND";
    }

    public Attraction {
        cityId = DomainGuards.requireNonBlank(cityId, "INVALID_CITY_ID", "Hãy chọn thành phố.");
        id = DomainGuards.requireNonBlank(id, "INVALID_ATTRACTION_ID", "Mã điểm tham quan không được để trống.");
        name = DomainGuards.requireNonBlank(name, "INVALID_ATTRACTION_NAME", "Tên điểm tham quan không được để trống.");
        interest = DomainGuards.requireNonNull(interest, "INVALID_ATTRACTION_INTEREST", "Sở thích không được để trống.");
        visitMinutes = DomainGuards.requirePositive(visitMinutes, "INVALID_VISIT_MINUTES", "Thời lượng tham quan phải lớn hơn 0.");
        if (estimatedCostVnd < 0) {
            throw new vn.travelmate.domain.exception.DomainException("INVALID_ESTIMATED_COST", "Chi phí dự kiến không được âm.");
        }
    }
}
