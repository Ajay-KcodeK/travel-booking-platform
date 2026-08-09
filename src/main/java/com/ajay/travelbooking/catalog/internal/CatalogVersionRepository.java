package com.ajay.travelbooking.catalog.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface CatalogVersionRepository extends JpaRepository<CatalogVersionEntity, UUID> {

    Optional<CatalogVersionEntity> findBySupplierVersion(String supplierVersion);
}
