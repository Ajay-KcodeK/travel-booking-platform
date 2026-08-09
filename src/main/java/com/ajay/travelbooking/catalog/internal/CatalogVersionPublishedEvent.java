package com.ajay.travelbooking.catalog.internal;

import java.time.Instant;
import java.util.UUID;

record CatalogVersionPublishedEvent(
        UUID catalogVersionId,
        String supplierVersion,
        int destinationCount,
        Instant publishedAt) {
}
