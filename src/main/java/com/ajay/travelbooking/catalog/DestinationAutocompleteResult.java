package com.ajay.travelbooking.catalog;

import java.util.List;

public record DestinationAutocompleteResult(
        List<DestinationSuggestion> items,
        String catalogVersion) {

    public DestinationAutocompleteResult {
        items = List.copyOf(items);
    }
}
