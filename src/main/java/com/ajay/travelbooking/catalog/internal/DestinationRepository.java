package com.ajay.travelbooking.catalog.internal;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

interface DestinationRepository extends JpaRepository<DestinationEntity, UUID> {

    @Query("""
            select destination
            from DestinationEntity destination
            where destination.catalogVersionId = :catalogVersionId
              and destination.normalizedName like concat(:prefix, '%')
            order by destination.normalizedName asc, destination.displayName asc
            """)
    List<DestinationEntity> findAutocomplete(
            @Param("catalogVersionId") UUID catalogVersionId,
            @Param("prefix") String prefix,
            Pageable pageable);
}
