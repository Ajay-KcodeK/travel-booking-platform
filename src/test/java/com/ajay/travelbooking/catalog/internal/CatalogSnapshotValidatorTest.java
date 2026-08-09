package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.catalog.DestinationType;
import com.ajay.travelbooking.catalog.SourceCatalogSnapshot;
import com.ajay.travelbooking.catalog.SourceDestination;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogSnapshotValidatorTest {

    private final CatalogSnapshotValidator validator = new CatalogSnapshotValidator();

    @Test
    void acceptsACompleteSnapshot() {
        SourceCatalogSnapshot snapshot = new SourceCatalogSnapshot(
                "supplier-v1",
                List.of(destination("supplier-london", "London", "GB")));

        assertThatCode(() -> validator.validate(snapshot)).doesNotThrowAnyException();
    }

    @Test
    void rejectsMissingSnapshot() {
        assertThatThrownBy(() -> validator.validate(null))
                .isInstanceOf(InvalidCatalogSnapshotException.class)
                .hasMessage("Supplier returned no catalogue snapshot");
    }

    @Test
    void rejectsAnEmptyDestinationList() {
        SourceCatalogSnapshot snapshot = new SourceCatalogSnapshot("supplier-v1", List.of());

        assertThatThrownBy(() -> validator.validate(snapshot))
                .isInstanceOf(InvalidCatalogSnapshotException.class)
                .hasMessage("Catalogue contains no destinations");
    }

    @Test
    void rejectsDuplicateSupplierIdsAfterTrimming() {
        SourceCatalogSnapshot snapshot = new SourceCatalogSnapshot(
                "supplier-v1",
                List.of(
                        destination("supplier-london", "London", "GB"),
                        destination(" supplier-london ", "Greater London", "GB")));

        assertThatThrownBy(() -> validator.validate(snapshot))
                .isInstanceOf(InvalidCatalogSnapshotException.class)
                .hasMessageContaining("Duplicate supplier destination ID");
    }

    @Test
    void rejectsLowercaseCountryCode() {
        SourceCatalogSnapshot snapshot = new SourceCatalogSnapshot(
                "supplier-v1",
                List.of(destination("supplier-london", "London", "gb")));

        assertThatThrownBy(() -> validator.validate(snapshot))
                .isInstanceOf(InvalidCatalogSnapshotException.class)
                .hasMessageContaining("two uppercase letters");
    }

    @Test
    void rejectsNullDestinationWithoutLeakingANullPointerException() {
        SourceCatalogSnapshot snapshot = new SourceCatalogSnapshot(
                "supplier-v1",
                java.util.Arrays.asList((SourceDestination) null));

        assertThatThrownBy(() -> validator.validate(snapshot))
                .isInstanceOf(InvalidCatalogSnapshotException.class)
                .hasMessage("Destination at index 0 is null");
    }

    private static SourceDestination destination(String supplierId, String name, String countryCode) {
        return new SourceDestination(
                supplierId,
                DestinationType.CITY,
                name,
                countryCode,
                "United Kingdom");
    }
}
