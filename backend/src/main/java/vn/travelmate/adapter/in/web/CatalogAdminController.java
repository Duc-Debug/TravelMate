package vn.travelmate.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.travelmate.application.port.in.ManageCatalogUseCase;
import vn.travelmate.application.port.in.ManageCatalogUseCase.AttractionInput;
import vn.travelmate.application.port.in.ManageCatalogUseCase.Catalog;
import vn.travelmate.application.port.in.ManageCatalogUseCase.EntryNotFoundException;
import vn.travelmate.domain.Attraction;
import vn.travelmate.domain.Destination;

@RestController
@RequestMapping("/api/admin/catalog")
public class CatalogAdminController {
    private final ManageCatalogUseCase catalog;

    public CatalogAdminController(ManageCatalogUseCase catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public Catalog listCatalog() {
        return catalog.listCatalog();
    }

    @PostMapping("/destinations")
    @ResponseStatus(HttpStatus.CREATED)
    public Destination addDestination(@RequestBody DestinationInput input) {
        return catalog.addDestination(input.name());
    }

    @PostMapping("/attractions")
    @ResponseStatus(HttpStatus.CREATED)
    public Attraction addAttraction(@RequestBody AttractionInput input) {
        return catalog.addAttraction(input);
    }

    @PutMapping("/destinations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editDestination(@PathVariable String id, @RequestBody DestinationInput input) {
        catalog.editDestination(id, input.name());
    }

    @PutMapping("/attractions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editAttraction(@PathVariable String id, @RequestBody AttractionInput input) {
        catalog.editAttraction(id, input);
    }

    @PostMapping("/destinations/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateDestination(@PathVariable String id) {
        catalog.deactivateDestination(id);
    }

    @PostMapping("/attractions/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateAttraction(@PathVariable String id) {
        catalog.deactivateAttraction(id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalidInput(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail malformedInput() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Provide valid catalog data in JSON.");
    }

    @ExceptionHandler(EntryNotFoundException.class)
    ProblemDetail entryNotFound(EntryNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    public record DestinationInput(String name) {}
}
