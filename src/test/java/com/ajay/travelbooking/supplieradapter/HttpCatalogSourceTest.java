package com.ajay.travelbooking.supplieradapter;

import com.ajay.travelbooking.catalog.DestinationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpCatalogSourceTest {

    private MockRestServiceServer server;
    private HttpCatalogSource source;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://supplier.test");
        server = MockRestServiceServer.bindTo(builder).build();
        source = new HttpCatalogSource(builder.build());
    }

    @Test
    void mapsSupplierJsonIntoTheCatalogPortModel() {
        server.expect(once(), requestTo("https://supplier.test/catalog/destinations"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "version": "supplier-v1",
                          "destinations": [
                            {
                              "id": "supplier-paris",
                              "type": "city",
                              "name": "Paris",
                              "countryCode": "FR",
                              "countryName": "France"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        var snapshot = source.fetchDestinationCatalog();

        assertThat(snapshot.version()).isEqualTo("supplier-v1");
        assertThat(snapshot.destinations()).singleElement().satisfies(destination -> {
            assertThat(destination.supplierId()).isEqualTo("supplier-paris");
            assertThat(destination.type()).isEqualTo(DestinationType.CITY);
            assertThat(destination.name()).isEqualTo("Paris");
            assertThat(destination.countryCode()).isEqualTo("FR");
        });
        server.verify();
    }

    @Test
    void mapsUnknownSupplierTypeToInvalidDomainInputForValidation() {
        server.expect(requestTo("https://supplier.test/catalog/destinations"))
                .andRespond(withSuccess("""
                        {
                          "version": "supplier-v1",
                          "destinations": [
                            {
                              "id": "supplier-mystery",
                              "type": "planet",
                              "name": "Unknown",
                              "countryCode": "GB",
                              "countryName": "United Kingdom"
                            }
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        var snapshot = source.fetchDestinationCatalog();

        assertThat(snapshot.destinations()).singleElement()
                .extracting(destination -> destination.type())
                .isNull();
        server.verify();
    }

    @Test
    void propagatesSupplierServerFailureWithoutInventingCatalogData() {
        server.expect(requestTo("https://supplier.test/catalog/destinations"))
                .andRespond(withServerError());

        assertThatThrownBy(source::fetchDestinationCatalog)
                .isInstanceOf(RestClientResponseException.class);
        server.verify();
    }
}
