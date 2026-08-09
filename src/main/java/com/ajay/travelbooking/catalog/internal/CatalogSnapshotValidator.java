package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.catalog.SourceCatalogSnapshot;
import com.ajay.travelbooking.catalog.SourceDestination;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

@Component
class CatalogSnapshotValidator {

    private static final Pattern COUNTRY_CODE = Pattern.compile("[A-Z]{2}");

    void validate(SourceCatalogSnapshot snapshot) {
        if (snapshot == null) {
            throw new InvalidCatalogSnapshotException("Supplier returned no catalogue snapshot");
        }
        requireText(snapshot.version(), "Catalogue version", 100);
        if (snapshot.destinations().isEmpty()) {
            throw new InvalidCatalogSnapshotException("Catalogue contains no destinations");
        }

        Set<String> supplierIds = new HashSet<>();
        for (int index = 0; index < snapshot.destinations().size(); index++) {
            SourceDestination destination = snapshot.destinations().get(index);
            if (destination == null) {
                throw new InvalidCatalogSnapshotException("Destination at index " + index + " is null");
            }
            requireText(destination.supplierId(), "Supplier destination ID", 100);
            if (!supplierIds.add(destination.supplierId().trim())) {
                throw new InvalidCatalogSnapshotException(
                        "Duplicate supplier destination ID: " + destination.supplierId());
            }
            if (destination.type() == null) {
                throw new InvalidCatalogSnapshotException(
                        "Destination type is required for " + destination.supplierId());
            }
            requireText(destination.name(), "Destination name", 200);
            requireText(destination.countryName(), "Country name", 200);
            if (destination.countryCode() == null
                    || !COUNTRY_CODE.matcher(destination.countryCode()).matches()) {
                throw new InvalidCatalogSnapshotException(
                        "Country code must be two uppercase letters for " + destination.supplierId());
            }
        }
    }

    private static void requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidCatalogSnapshotException(field + " is required");
        }
        if (value.length() > maxLength) {
            throw new InvalidCatalogSnapshotException(field + " exceeds " + maxLength + " characters");
        }
    }
}
