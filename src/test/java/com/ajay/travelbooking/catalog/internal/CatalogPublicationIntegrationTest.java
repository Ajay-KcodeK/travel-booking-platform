package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.TestcontainersConfiguration;
import com.ajay.travelbooking.catalog.DestinationCatalog;
import com.ajay.travelbooking.catalog.DestinationType;
import com.ajay.travelbooking.catalog.SourceCatalogSnapshot;
import com.ajay.travelbooking.catalog.SourceDestination;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "travel.catalog.sync-on-startup=false")
@Import(TestcontainersConfiguration.class)
class CatalogPublicationIntegrationTest {

    @Autowired
    CatalogPublicationService publicationService;

    @Autowired
    DestinationCatalog destinationCatalog;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearPublishedCatalogData() {
        jdbcTemplate.execute("""
                truncate table
                    catalog.active_catalog,
                    catalog.destination,
                    catalog.catalog_version,
                    platform.outbox_event
                """);
    }

    @Test
    void publishesCatalogAndTreatsTheSameSupplierVersionAsIdempotent() {
        SourceCatalogSnapshot snapshot = snapshot(
                "supplier-v1",
                destination("supplier-london", "London", "GB", "United Kingdom"),
                destination("supplier-londonderry", "Londonderry", "GB", "United Kingdom"));

        CatalogPublicationResult first = publicationService.publish(snapshot);
        CatalogPublicationResult repeated = publicationService.publish(snapshot);

        assertThat(first.status()).isEqualTo(CatalogPublicationResult.Status.PUBLISHED);
        assertThat(repeated.status()).isEqualTo(CatalogPublicationResult.Status.ALREADY_PUBLISHED);
        assertThat(count("catalog.catalog_version")).isEqualTo(1);
        assertThat(count("catalog.destination")).isEqualTo(2);
        assertThat(count("catalog.active_catalog")).isEqualTo(1);
        assertThat(count("platform.outbox_event")).isEqualTo(1);

        var autocomplete = destinationCatalog.autocomplete("lo", 10);
        assertThat(autocomplete.catalogVersion()).isEqualTo("supplier-v1");
        assertThat(autocomplete.items())
                .extracting(item -> item.displayName())
                .containsExactly("London, United Kingdom", "Londonderry, United Kingdom");
    }

    @Test
    void atomicallySwitchesActiveVersionAndKeepsPublicIdsStable() {
        publicationService.publish(snapshot(
                "supplier-v1",
                destination("supplier-london", "London", "GB", "United Kingdom")));
        var londonV1 = destinationCatalog.autocomplete("lo", 10).items().getFirst();

        publicationService.publish(snapshot(
                "supplier-v2",
                destination("supplier-london", "London", "GB", "United Kingdom"),
                destination("supplier-paris", "Paris", "FR", "France")));
        var londonV2 = destinationCatalog.autocomplete("lo", 10).items().getFirst();

        assertThat(londonV2.id()).isEqualTo(londonV1.id());
        assertThat(destinationCatalog.autocomplete("pa", 10).catalogVersion()).isEqualTo("supplier-v2");
        assertThat(statusOf("supplier-v1")).isEqualTo("SUPERSEDED");
        assertThat(statusOf("supplier-v2")).isEqualTo("PUBLISHED");
        assertThat(count("catalog.active_catalog")).isEqualTo(1);
        assertThat(count("catalog.destination")).isEqualTo(3);
        assertThat(count("platform.outbox_event")).isEqualTo(2);
    }

    private long count(String table) {
        Long result = jdbcTemplate.queryForObject("select count(*) from " + table, Long.class);
        return result == null ? 0 : result;
    }

    private String statusOf(String supplierVersion) {
        return jdbcTemplate.queryForObject(
                "select status from catalog.catalog_version where supplier_version = ?",
                String.class,
                supplierVersion);
    }

    private static SourceCatalogSnapshot snapshot(String version, SourceDestination... destinations) {
        return new SourceCatalogSnapshot(version, List.of(destinations));
    }

    private static SourceDestination destination(
            String supplierId,
            String name,
            String countryCode,
            String countryName) {
        return new SourceDestination(
                supplierId,
                DestinationType.CITY,
                name,
                countryCode,
                countryName);
    }
}
