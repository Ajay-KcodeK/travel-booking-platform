package com.ajay.travelbooking.search;

import com.ajay.travelbooking.catalog.DestinationAutocompleteResult;
import com.ajay.travelbooking.catalog.DestinationCatalog;
import com.ajay.travelbooking.catalog.DestinationSuggestion;
import com.ajay.travelbooking.catalog.DestinationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DestinationAutocompleteController.class)
@Import({ApiExceptionHandler.class, CorrelationIdFilter.class})
class DestinationAutocompleteControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    DestinationCatalog destinationCatalog;

    @Test
    void returnsStableAutocompleteContractAndCorrelationId() throws Exception {
        UUID londonId = UUID.fromString("21d35807-d5db-3c96-a7ec-b5f37743b33a");
        given(destinationCatalog.autocomplete("Lo", 10)).willReturn(new DestinationAutocompleteResult(
                List.of(new DestinationSuggestion(
                        londonId,
                        DestinationType.CITY,
                        "London, United Kingdom",
                        "GB")),
                "synthetic-v1"));

        mockMvc.perform(get("/api/v1/destinations/autocomplete")
                        .queryParam("query", "Lo")
                        .queryParam("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(header().exists(CorrelationIdFilter.HEADER))
                .andExpect(jsonPath("$.catalogVersion").value("synthetic-v1"))
                .andExpect(jsonPath("$.items[0].id").value(londonId.toString()))
                .andExpect(jsonPath("$.items[0].type").value("CITY"))
                .andExpect(jsonPath("$.items[0].displayName").value("London, United Kingdom"))
                .andExpect(jsonPath("$.items[0].countryCode").value("GB"));
    }

    @Test
    void returnsProblemDetailWhenQueryIsTooShort() throws Exception {
        mockMvc.perform(get("/api/v1/destinations/autocomplete")
                        .queryParam("query", "L"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(header().exists(CorrelationIdFilter.HEADER))
                .andExpect(jsonPath("$.title").value("Request validation failed"))
                .andExpect(jsonPath("$.detail").value("autocomplete.query: size must be between 2 and 100"));
    }

    @Test
    void returnsProblemDetailWhenLimitIsOutsideTheContract() throws Exception {
        mockMvc.perform(get("/api/v1/destinations/autocomplete")
                        .queryParam("query", "Lo")
                        .queryParam("limit", "21"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Request validation failed"));
    }
}
