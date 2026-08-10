package com.ajay.travelbooking;

import com.ajay.travelbooking.catalog.CatalogSource;
import com.ajay.travelbooking.catalog.CatalogSyncResult;
import com.ajay.travelbooking.catalog.CatalogSynchronization;
import com.ajay.travelbooking.catalog.DestinationType;
import com.ajay.travelbooking.catalog.SourceCatalogSnapshot;
import com.ajay.travelbooking.catalog.SourceDestination;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "travel.catalog.sync-on-startup=false")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class CatalogSliceEndToEndTest {

    @Autowired
    CatalogSynchronization catalogSynchronization;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CatalogSource catalogSource;

    @Test
    void exposesLivenessAndDatabaseBackedReadinessOnTheApplicationPort() throws Exception {
        mockMvc.perform(get("/livez"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/readyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void synchronizesSupplierCatalogAndServesTravellerAutocomplete() throws Exception {
        given(catalogSource.fetchDestinationCatalog()).willReturn(new SourceCatalogSnapshot(
                "synthetic-e2e-v1",
                List.of(
                        destination("supplier-london", "London", "GB", "United Kingdom"),
                        destination("supplier-londonderry", "Londonderry", "GB", "United Kingdom"),
                        destination("supplier-paris", "Paris", "FR", "France"))));

        CatalogSyncResult syncResult = catalogSynchronization.synchronize();

        assertThat(syncResult.status()).isEqualTo(CatalogSyncResult.Status.PUBLISHED);
        assertThat(syncResult.publishedDestinations()).isEqualTo(3);

        mockMvc.perform(get("/api/v1/destinations/autocomplete")
                        .queryParam("query", "Lo")
                        .queryParam("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"))
                .andExpect(jsonPath("$.catalogVersion").value("synthetic-e2e-v1"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].displayName").value("London, United Kingdom"))
                .andExpect(jsonPath("$.items[1].displayName").value("Londonderry, United Kingdom"));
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
