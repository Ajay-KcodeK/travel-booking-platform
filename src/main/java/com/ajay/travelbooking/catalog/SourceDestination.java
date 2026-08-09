package com.ajay.travelbooking.catalog;

public record SourceDestination(
        String supplierId,
        DestinationType type,
        String name,
        String countryCode,
        String countryName) {
}
