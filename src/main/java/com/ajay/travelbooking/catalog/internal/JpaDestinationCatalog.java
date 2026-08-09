package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.catalog.DestinationAutocompleteResult;
import com.ajay.travelbooking.catalog.DestinationCatalog;
import com.ajay.travelbooking.catalog.DestinationSuggestion;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class JpaDestinationCatalog implements DestinationCatalog {

    private final ActiveCatalogRepository activeCatalogRepository;
    private final CatalogVersionRepository versionRepository;
    private final DestinationRepository destinationRepository;
    private final Timer queryTimer;

    JpaDestinationCatalog(
            ActiveCatalogRepository activeCatalogRepository,
            CatalogVersionRepository versionRepository,
            DestinationRepository destinationRepository,
            MeterRegistry meterRegistry) {
        this.activeCatalogRepository = activeCatalogRepository;
        this.versionRepository = versionRepository;
        this.destinationRepository = destinationRepository;
        this.queryTimer = meterRegistry.timer("travel.catalog.autocomplete.duration");
    }

    @Override
    @Transactional(readOnly = true)
    public DestinationAutocompleteResult autocomplete(String query, int limit) {
        String normalized = CatalogTextNormalizer.normalize(query);
        if (normalized.length() < 2 || normalized.length() > 100) {
            throw new IllegalArgumentException("Query must contain between 2 and 100 characters");
        }
        if (limit < 1 || limit > 20) {
            throw new IllegalArgumentException("Limit must be between 1 and 20");
        }
        return queryTimer.record(() -> findSuggestions(normalized, limit));
    }

    private DestinationAutocompleteResult findSuggestions(String normalized, int limit) {
        ActiveCatalogEntity activeCatalog = activeCatalogRepository
                .findById(ActiveCatalogEntity.SINGLETON_ID)
                .orElse(null);
        if (activeCatalog == null) {
            return new DestinationAutocompleteResult(List.of(), null);
        }

        String supplierVersion = versionRepository.findById(activeCatalog.catalogVersionId())
                .map(CatalogVersionEntity::supplierVersion)
                .orElseThrow(() -> new IllegalStateException("Active catalogue version is missing"));
        List<DestinationSuggestion> suggestions = destinationRepository
                .findAutocomplete(activeCatalog.catalogVersionId(), normalized, PageRequest.of(0, limit))
                .stream()
                .map(destination -> new DestinationSuggestion(
                        destination.publicId(),
                        destination.type(),
                        destination.displayName(),
                        destination.countryCode()))
                .toList();
        return new DestinationAutocompleteResult(suggestions, supplierVersion);
    }
}
