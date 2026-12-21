package vn.travelmate.domain.model;

import vn.travelmate.domain.validation.DomainGuards;

public record City(String id, String name) {
    public City {
        id = DomainGuards.requireNonBlank(id, "INVALID_CITY_ID", "Hãy chọn thành phố.");
        name = DomainGuards.requireNonBlank(name, "INVALID_CITY_NAME", "Tên thành phố không được để trống.");
    }
}
