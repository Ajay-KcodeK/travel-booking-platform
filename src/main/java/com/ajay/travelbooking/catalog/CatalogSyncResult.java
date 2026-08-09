package com.ajay.travelbooking.catalog;

public record CatalogSyncResult(
        Status status,
        String supplierVersion,
        int publishedDestinations,
        String message) {

    public enum Status {
        PUBLISHED,
        ALREADY_PUBLISHED,
        REJECTED
    }
}
