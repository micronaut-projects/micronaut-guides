package example.micronaut

import io.micrometer.core.instrument.MeterRegistry
import io.micronaut.http.HttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import spock.lang.Specification

@MicronautTest
class BookMetricsSpec extends Specification {

    @Inject
    @Client('/')
    HttpClient client

    @Inject
    MeterRegistry meterRegistry

    @Inject
    MicroserviceBooksNumberService booksNumberService

    void 'records request meters and latest book count'() {
        when:
        client.toBlocking().exchange(HttpRequest.GET('/books'), String)
        client.toBlocking().exchange(HttpRequest.GET('/books/9781491950357'), String)

        then:
        meterRegistry.find('books.index').timer().count() == 1
        meterRegistry.find('books.find').counter().count() == 1

        when:
        booksNumberService.updateNumber()

        then:
        meterRegistry.find('microserviceBooksNumber.latest').gauge().value() == 2.0
    }
}
