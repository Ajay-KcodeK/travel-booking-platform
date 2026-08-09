package com.ajay.travelbooking.catalog;

public interface DestinationCatalog {

    DestinationAutocompleteResult autocomplete(String query, int limit);
}
