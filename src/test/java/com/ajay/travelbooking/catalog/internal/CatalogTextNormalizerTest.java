package com.ajay.travelbooking.catalog.internal;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogTextNormalizerTest {

    @Test
    void normalizesCaseAccentsAndWhitespaceForSearching() {
        String normalized = CatalogTextNormalizer.normalize("  Île   DE  Frânce  ");

        assertThat(normalized).isEqualTo("ile de france");
    }

    @Test
    void returnsEmptyTextWhenSupplierValueIsNull() {
        assertThat(CatalogTextNormalizer.normalize(null)).isEmpty();
    }

    @Test
    void usesLocaleIndependentLowercasing() {
        assertThat(CatalogTextNormalizer.normalize("ISTANBUL")).isEqualTo("istanbul");
    }
}
