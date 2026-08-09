package com.ajay.travelbooking.catalog;

/**
 * Provider port implemented by a supplier adapter.
 */
public interface CatalogSource {

    SourceCatalogSnapshot fetchDestinationCatalog();
}
