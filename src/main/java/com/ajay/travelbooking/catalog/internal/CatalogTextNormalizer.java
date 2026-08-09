package com.ajay.travelbooking.catalog.internal;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

final class CatalogTextNormalizer {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private CatalogTextNormalizer() {
    }

    static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFKD);
        String withoutMarks = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        return WHITESPACE.matcher(withoutMarks.trim())
                .replaceAll(" ")
                .toLowerCase(Locale.ROOT);
    }
}
