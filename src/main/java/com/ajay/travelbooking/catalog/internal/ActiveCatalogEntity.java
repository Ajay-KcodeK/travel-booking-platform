package com.ajay.travelbooking.catalog.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "catalog", name = "active_catalog")
class ActiveCatalogEntity {

    static final int SINGLETON_ID = 1;

    @Id
    private Integer id;

    @Column(name = "catalog_version_id", nullable = false, unique = true)
    private UUID catalogVersionId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected ActiveCatalogEntity() {
    }

    ActiveCatalogEntity(UUID catalogVersionId, Instant updatedAt) {
        this.id = SINGLETON_ID;
        this.catalogVersionId = catalogVersionId;
        this.updatedAt = updatedAt;
    }

    UUID catalogVersionId() {
        return catalogVersionId;
    }

    void activate(UUID newVersionId, Instant when) {
        catalogVersionId = newVersionId;
        updatedAt = when;
    }
}
