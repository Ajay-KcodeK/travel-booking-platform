package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.catalog.CatalogSource;
import com.ajay.travelbooking.catalog.CatalogSyncResult;
import com.ajay.travelbooking.catalog.CatalogSynchronization;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class CatalogSynchronizationService implements CatalogSynchronization {

    private static final Logger LOGGER = LoggerFactory.getLogger(CatalogSynchronizationService.class);

    private final CatalogSource catalogSource;
    private final CatalogSnapshotValidator validator;
    private final CatalogPublicationService publicationService;
    private final Counter rejectedCounter;
    private final Timer syncTimer;

    CatalogSynchronizationService(
            CatalogSource catalogSource,
            CatalogSnapshotValidator validator,
            CatalogPublicationService publicationService,
            MeterRegistry meterRegistry) {
        this.catalogSource = catalogSource;
        this.validator = validator;
        this.publicationService = publicationService;
        this.rejectedCounter = meterRegistry.counter("travel.catalog.sync.rejected");
        this.syncTimer = meterRegistry.timer("travel.catalog.sync.duration");
    }

    @Override
    public CatalogSyncResult synchronize() {
        return syncTimer.record(this::synchronizeMeasured);
    }

    private CatalogSyncResult synchronizeMeasured() {
        var snapshot = catalogSource.fetchDestinationCatalog();
        try {
            validator.validate(snapshot);
        } catch (InvalidCatalogSnapshotException exception) {
            rejectedCounter.increment();
            LOGGER.warn("Catalogue synchronization rejected: {}", exception.getMessage());
            return new CatalogSyncResult(
                    CatalogSyncResult.Status.REJECTED,
                    snapshot == null ? null : snapshot.version(),
                    0,
                    exception.getMessage());
        }

        CatalogPublicationResult publication = publicationService.publish(snapshot);
        CatalogSyncResult.Status status = publication.status() == CatalogPublicationResult.Status.PUBLISHED
                ? CatalogSyncResult.Status.PUBLISHED
                : CatalogSyncResult.Status.ALREADY_PUBLISHED;
        LOGGER.info(
                "Catalogue synchronization completed: status={}, supplierVersion={}, destinations={}",
                status,
                publication.supplierVersion(),
                publication.destinationCount());
        return new CatalogSyncResult(
                status,
                publication.supplierVersion(),
                publication.destinationCount(),
                "Catalogue synchronization completed");
    }
}
