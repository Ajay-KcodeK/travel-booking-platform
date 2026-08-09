package com.ajay.travelbooking.catalog.internal;

record CatalogPublicationResult(Status status, String supplierVersion, int destinationCount) {

    enum Status {
        PUBLISHED,
        ALREADY_PUBLISHED
    }
}
