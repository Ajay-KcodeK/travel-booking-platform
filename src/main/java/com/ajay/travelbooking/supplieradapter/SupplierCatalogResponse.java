package com.ajay.travelbooking.supplieradapter;

import java.util.List;

record SupplierCatalogResponse(String version, List<SupplierDestinationResponse> destinations) {
}

record SupplierDestinationResponse(
        String id,
        String type,
        String name,
        String countryCode,
        String countryName) {
}
