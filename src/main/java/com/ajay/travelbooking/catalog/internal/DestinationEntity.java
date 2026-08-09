package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.catalog.DestinationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(schema = "catalog", name = "destination")
class DestinationEntity {

    @Id
    private UUID id;

    @Column(name = "public_id", nullable = false)
    private UUID publicId;

    @Column(name = "catalog_version_id", nullable = false)
    private UUID catalogVersionId;

    @Column(name = "supplier_id", nullable = false, length = 100)
    private String supplierId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DestinationType type;

    @Column(name = "display_name", nullable = false, length = 410)
    private String displayName;

    @Column(name = "normalized_name", nullable = false, length = 410)
    private String normalizedName;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    protected DestinationEntity() {
    }

    DestinationEntity(
            UUID id,
            UUID publicId,
            UUID catalogVersionId,
            String supplierId,
            DestinationType type,
            String displayName,
            String normalizedName,
            String countryCode) {
        this.id = id;
        this.publicId = publicId;
        this.catalogVersionId = catalogVersionId;
        this.supplierId = supplierId;
        this.type = type;
        this.displayName = displayName;
        this.normalizedName = normalizedName;
        this.countryCode = countryCode;
    }

    UUID id() {
        return id;
    }

    UUID publicId() {
        return publicId;
    }

    DestinationType type() {
        return type;
    }

    String displayName() {
        return displayName;
    }

    String countryCode() {
        return countryCode;
    }
}
