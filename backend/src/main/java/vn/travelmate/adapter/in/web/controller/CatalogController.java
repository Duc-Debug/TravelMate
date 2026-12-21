package vn.travelmate.adapter.in.web.controller;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.travelmate.adapter.in.web.exception.SessionApiException;
import vn.travelmate.application.port.in.ListAttractionsUseCase;
import vn.travelmate.application.port.in.ManageCatalogUseCase;
import vn.travelmate.domain.model.Attraction;
import vn.travelmate.domain.model.City;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private static final String HEADER = "X-TravelMate-Request";
    private final ListAttractionsUseCase list;
    private final ManageCatalogUseCase catalog;

    public CatalogController(ListAttractionsUseCase list, ManageCatalogUseCase catalog) {
        this.list = list;
        this.catalog = catalog;
    }

    private void requireHeader(String header) {
        if (!"1".equals(header)) throw SessionApiException.csrfRejected();
    }

    public record InterestResponse(String id, String name) {}

    @GetMapping("/interests")
    public List<InterestResponse> interests() {
        return catalog.interests().stream().map(i -> new InterestResponse(i.id(), i.name())).toList();
    }

    @GetMapping("/cities")
    public List<CityResponse> cities() {
        return catalog.cities().stream().map(CityResponse::from).toList();
    }

    @GetMapping("/attractions")
    public List<AttractionResponse> attractions() {
        return list.listAttractions().stream().map(AttractionResponse::from).toList();
    }

    @PostMapping("/cities")
    @ResponseStatus(HttpStatus.CREATED)
    public CityResponse createCity(@RequestHeader(value = HEADER, required = false) String header,
                                   @RequestBody CityRequest request) {
        return updateCity(header, null, request);
    }

    @PutMapping("/cities/{id}")
    public CityResponse updateCity(@RequestHeader(value = HEADER, required = false) String header,
                                   @PathVariable String id, @RequestBody CityRequest request) {
        requireHeader(header);
        return CityResponse.from(catalog.saveCity(id, request.name()));
    }

    @PostMapping("/attractions")
    @ResponseStatus(HttpStatus.CREATED)
    public AttractionResponse create(@RequestHeader(value = HEADER, required = false) String header,
                                     @RequestBody AttractionRequest request) {
        return update(header, null, request);
    }

    @PutMapping("/attractions/{id}")
    public AttractionResponse update(@RequestHeader(value = HEADER, required = false) String header,
                                     @PathVariable String id, @RequestBody AttractionRequest request) {
        requireHeader(header);
        return AttractionResponse.from(catalog.saveAttraction(id, request.cityId(), request.name(),
                request.interestId(), integer(request.visitMinutes(), "visitMinutes"),
                integer(request.estimatedCostVnd(), "estimatedCostVnd")));
    }

    @PatchMapping("/cities/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateCity(@RequestHeader(value = HEADER, required = false) String header,
                               @PathVariable String id, @RequestBody StatusRequest request) {
        requireHeader(header);
        request.requireInactive();
        catalog.deactivateCity(id);
    }

    @PatchMapping("/attractions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@RequestHeader(value = HEADER, required = false) String header,
                           @PathVariable String id, @RequestBody StatusRequest request) {
        requireHeader(header);
        request.requireInactive();
        catalog.deactivateAttraction(id);
    }

    public record StatusRequest(Boolean active) {
        void requireInactive() {
            if (!Boolean.FALSE.equals(active)) throw SessionApiException.invalidField("active", "Chỉ hỗ trợ ngừng sử dụng.");
        }
    }

    public record CityRequest(String name) {}

    public record CityResponse(String id, String name) {
        static CityResponse from(City city) {
            return new CityResponse(city.id(), city.name());
        }
    }

    public record AttractionRequest(String cityId, String name, String interestId,
                                    BigDecimal visitMinutes, BigDecimal estimatedCostVnd) {}

    private int integer(BigDecimal value, String field) {
        if (value == null) throw SessionApiException.invalidField(field, "Hãy nhập giá trị.");
        try {
            return value.intValueExact();
        } catch (ArithmeticException e) {
            throw SessionApiException.invalidField(field, "Hãy nhập số nguyên hợp lệ.");
        }
    }

    public record AttractionResponse(String id, String name, String interestId, String interest,
                                     int visitMinutes,
                                     int estimatedCostVnd, String cityId) {
        static AttractionResponse from(Attraction a) {
            return new AttractionResponse(a.id(), a.name(), a.interest().id(), a.interest().name(),
                    a.visitMinutes(), a.estimatedCostVnd(), a.cityId());
        }
    }
}
