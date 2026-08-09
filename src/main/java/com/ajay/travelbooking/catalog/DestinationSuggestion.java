package com.ajay.travelbooking.catalog;

import java.util.UUID;

public record DestinationSuggestion(
        UUID id,
        DestinationType type,
        String displayName,
        String countryCode) {
}
