package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.catalog.SourceCatalogSnapshot;
import com.ajay.travelbooking.catalog.SourceDestination;
import com.ajay.travelbooking.platform.OutboxWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
class CatalogPublicationService {

    private static final String EVENT_TYPE = "catalog.catalog-version-published";

    private final CatalogVersionRepository versionRepository;
    private final DestinationRepository destinationRepository;
    private final ActiveCatalogRepository activeCatalogRepository;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    CatalogPublicationService(
            CatalogVersionRepository versionRepository,
            DestinationRepository destinationRepository,
            ActiveCatalogRepository activeCatalogRepository,
            OutboxWriter outboxWriter,
            Clock clock) {
        this.versionRepository = versionRepository;
        this.destinationRepository = destinationRepository;
        this.activeCatalogRepository = activeCatalogRepository;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Transactional
    CatalogPublicationResult publish(SourceCatalogSnapshot snapshot) {
        var existing = versionRepository.findBySupplierVersion(snapshot.version());
        if (existing.isPresent()) {
            return new CatalogPublicationResult(
                    CatalogPublicationResult.Status.ALREADY_PUBLISHED,
                    existing.get().supplierVersion(),
                    snapshot.destinations().size());
        }

        Instant now = Instant.now(clock);
        UUID versionId = UUID.randomUUID();
        CatalogVersionEntity version = versionRepository.save(
                new CatalogVersionEntity(versionId, snapshot.version(), now));

        List<DestinationEntity> destinations = snapshot.destinations().stream()
                .map(source -> toEntity(versionId, source))
                .toList();
        destinationRepository.saveAll(destinations);

        ActiveCatalogEntity activeCatalog = activeCatalogRepository
                .findById(ActiveCatalogEntity.SINGLETON_ID)
                .orElse(null);
        if (activeCatalog == null) {
            activeCatalog = new ActiveCatalogEntity(versionId, now);
        } else {
            UUID previousVersionId = activeCatalog.catalogVersionId();
            if (!previousVersionId.equals(versionId)) {
                versionRepository.findById(previousVersionId).ifPresent(CatalogVersionEntity::supersede);
            }
            activeCatalog.activate(versionId, now);
        }

        version.publish(destinations.size(), now);
        activeCatalogRepository.save(activeCatalog);
        outboxWriter.append(
                EVENT_TYPE,
                1,
                "catalog-version",
                versionId.toString(),
                new CatalogVersionPublishedEvent(
                        versionId,
                        snapshot.version(),
                        destinations.size(),
                        now));

        return new CatalogPublicationResult(
                CatalogPublicationResult.Status.PUBLISHED,
                snapshot.version(),
                destinations.size());
    }

    private static DestinationEntity toEntity(UUID versionId, SourceDestination source) {
        String publicIdentity = "destination:" + source.supplierId().trim();
        UUID publicId = UUID.nameUUIDFromBytes(publicIdentity.getBytes(StandardCharsets.UTF_8));
        String displayName = source.name().trim() + ", " + source.countryName().trim();
        return new DestinationEntity(
                UUID.randomUUID(),
                publicId,
                versionId,
                source.supplierId().trim(),
                source.type(),
                displayName,
                CatalogTextNormalizer.normalize(displayName),
                source.countryCode());
    }
}
