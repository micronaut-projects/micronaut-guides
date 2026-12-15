package example.micronaut

import io.micrometer.core.instrument.MeterRegistry
import io.micronaut.http.HttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@MicronautTest
class BookMetricsTest {

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var meterRegistry: MeterRegistry

    @Inject
    lateinit var booksNumberService: MicroserviceBooksNumberService

    @Test
    fun recordsRequestMetersAndLatestBookCount() {
        client.toBlocking().exchange(HttpRequest.GET<Any>("/books"), String::class.java)
        client.toBlocking().exchange(HttpRequest.GET<Any>("/books/9781491950357"), String::class.java)

        assertEquals(1, meterRegistry.find("books.index").timer().count())
        assertEquals(1, meterRegistry.find("books.find").counter().count())

        booksNumberService.updateNumber()
        assertEquals(2.0, meterRegistry.find("microserviceBooksNumber.latest").gauge().value())
    }
}
