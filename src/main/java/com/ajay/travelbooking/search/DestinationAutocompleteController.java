package com.ajay.travelbooking.search;

import com.ajay.travelbooking.catalog.DestinationCatalog;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/destinations")
class DestinationAutocompleteController {

    private final DestinationCatalog destinationCatalog;

    DestinationAutocompleteController(DestinationCatalog destinationCatalog) {
        this.destinationCatalog = destinationCatalog;
    }

    @GetMapping("/autocomplete")
    DestinationAutocompleteResponse autocomplete(
            @RequestParam @Size(min = 2, max = 100) String query,
            @RequestParam(defaultValue = "10") @Min(1) @Max(20) int limit) {
        return DestinationAutocompleteResponse.from(destinationCatalog.autocomplete(query, limit));
    }
}
