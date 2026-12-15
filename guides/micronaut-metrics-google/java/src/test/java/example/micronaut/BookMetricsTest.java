package example.micronaut;

import io.micrometer.core.instrument.MeterRegistry;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@MicronautTest
class BookMetricsTest {

    @Inject
    @Client("/")
    HttpClient client;

    @Inject
    MeterRegistry meterRegistry;

    @Inject
    MicroserviceBooksNumberService booksNumberService;

    @Test
    void recordsRequestMetersAndLatestBookCount() {
        client.toBlocking().exchange(HttpRequest.GET("/books"), String.class);
        client.toBlocking().exchange(HttpRequest.GET("/books/9781491950357"), String.class);

        assertEquals(1, meterRegistry.find("books.index").timer().count());
        assertEquals(1, meterRegistry.find("books.find").counter().count());

        booksNumberService.updateNumber();
        assertEquals(2.0, meterRegistry.find("microserviceBooksNumber.latest").gauge().value());
    }
}
