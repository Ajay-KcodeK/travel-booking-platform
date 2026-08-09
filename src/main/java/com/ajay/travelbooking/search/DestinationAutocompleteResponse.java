package com.ajay.travelbooking.search;

import com.ajay.travelbooking.catalog.DestinationAutocompleteResult;

import java.util.List;
import java.util.UUID;

record DestinationAutocompleteResponse(
        List<Item> items,
        String catalogVersion) {

    static DestinationAutocompleteResponse from(DestinationAutocompleteResult result) {
        return new DestinationAutocompleteResponse(
                result.items().stream()
                        .map(item -> new Item(
                                item.id(),
                                item.type().name(),
                                item.displayName(),
                                item.countryCode()))
                        .toList(),
                result.catalogVersion());
    }

    record Item(UUID id, String type, String displayName, String countryCode) {
    }
}
