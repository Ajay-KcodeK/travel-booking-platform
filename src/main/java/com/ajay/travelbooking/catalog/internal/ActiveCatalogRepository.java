package com.ajay.travelbooking.catalog.internal;

import org.springframework.data.jpa.repository.JpaRepository;

interface ActiveCatalogRepository extends JpaRepository<ActiveCatalogEntity, Integer> {
}
