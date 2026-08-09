package com.ajay.travelbooking.catalog;

import java.util.List;

public record SourceCatalogSnapshot(String version, List<SourceDestination> destinations) {

    public SourceCatalogSnapshot {
        destinations = destinations == null ? List.of() : List.copyOf(destinations);
    }
}
