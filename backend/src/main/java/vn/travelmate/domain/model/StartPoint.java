package vn.travelmate.domain.model;

import vn.travelmate.domain.validation.DomainGuards;

public record StartPoint(String id, String cityId, String name) {
    public StartPoint {
        id = DomainGuards.requireNonBlank(id, "INVALID_START_POINT_ID", "Mã điểm xuất phát không được để trống.");
        cityId = DomainGuards.requireNonBlank(cityId, "INVALID_CITY_ID", "Hãy chọn thành phố.");
        name = DomainGuards.requireNonBlank(name, "INVALID_START_POINT_NAME", "Tên điểm xuất phát không được để trống.");
    }
}
