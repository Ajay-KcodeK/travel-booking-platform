package com.ajay.travelbooking.catalog.internal;

import com.ajay.travelbooking.catalog.CatalogSynchronization;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "travel.catalog", name = "sync-on-startup", havingValue = "true")
class CatalogStartupSynchronization implements ApplicationRunner {

    private final CatalogSynchronization synchronization;

    CatalogStartupSynchronization(CatalogSynchronization synchronization) {
        this.synchronization = synchronization;
    }

    @Override
    public void run(ApplicationArguments args) {
        synchronization.synchronize();
    }
}
