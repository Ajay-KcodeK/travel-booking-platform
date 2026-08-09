package com.ajay.travelbooking.platform.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {
}
