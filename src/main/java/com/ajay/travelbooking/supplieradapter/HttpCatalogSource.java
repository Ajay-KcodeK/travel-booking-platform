package com.ajay.travelbooking.supplieradapter;

import com.ajay.travelbooking.catalog.CatalogSource;
import com.ajay.travelbooking.catalog.DestinationType;
import com.ajay.travelbooking.catalog.SourceCatalogSnapshot;
import com.ajay.travelbooking.catalog.SourceDestination;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
class HttpCatalogSource implements CatalogSource {

    private final RestClient restClient;

    HttpCatalogSource(RestClient supplierRestClient) {
        this.restClient = supplierRestClient;
    }

    @Override
    public SourceCatalogSnapshot fetchDestinationCatalog() {
        SupplierCatalogResponse response = restClient.get()
                .uri("/catalog/destinations")
                .retrieve()
                .body(SupplierCatalogResponse.class);
        if (response == null) {
            return null;
        }
        List<SourceDestination> destinations = response.destinations() == null
                ? List.of()
                : response.destinations().stream().map(HttpCatalogSource::mapDestination).toList();
        return new SourceCatalogSnapshot(response.version(), destinations);
    }

    private static SourceDestination mapDestination(SupplierDestinationResponse response) {
        if (response == null) {
            return null;
        }
        DestinationType type = parseType(response.type());
        return new SourceDestination(
                response.id(),
                type,
                response.name(),
                response.countryCode(),
                response.countryName());
    }

    private static DestinationType parseType(String value) {
        if (value == null) {
            return null;
        }
        try {
            return DestinationType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
