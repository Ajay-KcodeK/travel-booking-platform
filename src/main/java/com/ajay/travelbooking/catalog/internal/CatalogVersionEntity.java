package com.ajay.travelbooking.catalog.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "catalog", name = "catalog_version")
class CatalogVersionEntity {

    @Id
    private UUID id;

    @Column(name = "supplier_version", nullable = false, unique = true, length = 100)
    private String supplierVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CatalogVersionStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "destination_count", nullable = false)
    private int destinationCount;

    @Version
    private long version;

    protected CatalogVersionEntity() {
    }

    CatalogVersionEntity(UUID id, String supplierVersion, Instant createdAt) {
        this.id = id;
        this.supplierVersion = supplierVersion;
        this.status = CatalogVersionStatus.STAGED;
        this.createdAt = createdAt;
    }

    UUID id() {
        return id;
    }

    String supplierVersion() {
        return supplierVersion;
    }

    CatalogVersionStatus status() {
        return status;
    }

    void publish(int count, Instant when) {
        if (status != CatalogVersionStatus.STAGED) {
            throw new IllegalStateException("Only a staged catalogue can be published");
        }
        destinationCount = count;
        publishedAt = when;
        status = CatalogVersionStatus.PUBLISHED;
    }

    void supersede() {
        if (status == CatalogVersionStatus.PUBLISHED) {
            status = CatalogVersionStatus.SUPERSEDED;
        }
    }
}
