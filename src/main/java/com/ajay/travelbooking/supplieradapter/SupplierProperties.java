package com.ajay.travelbooking.supplieradapter;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("travel.supplier")
record SupplierProperties(
        URI baseUrl,
        Duration connectTimeout,
        Duration readTimeout) {
}
