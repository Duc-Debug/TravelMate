package vn.travelmate.domain.model;

import vn.travelmate.domain.exception.DomainException;
import vn.travelmate.domain.validation.DomainGuards;

public record TravelLeg(String cityId, FromKind fromKind, String fromId, String toAttractionId, int minutes) {
    public enum FromKind {
        START_POINT,
        ATTRACTION
    }

    public TravelLeg {
        cityId = DomainGuards.requireNonBlank(cityId, "INVALID_CITY_ID", "Hãy chọn thành phố.");
        fromKind = DomainGuards.requireNonNull(fromKind, "INVALID_TRAVEL_LEG", "Loại điểm xuất phát không hợp lệ.");
        fromId = DomainGuards.requireNonBlank(fromId, "INVALID_TRAVEL_LEG", "Điểm đi không được để trống.");
        toAttractionId = DomainGuards.requireNonBlank(toAttractionId, "INVALID_TRAVEL_LEG", "Điểm đến không được để trống.");
        if (fromKind == FromKind.ATTRACTION && fromId.equals(toAttractionId)) {
            throw new DomainException("INVALID_TRAVEL_LEG", "Điểm đi và điểm đến không được trùng nhau.");
        }
        if (minutes < 0) {
            throw new DomainException("INVALID_TRAVEL_MINUTES", "Thời gian di chuyển không được âm.");
        }
    }
}
