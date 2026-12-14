package example.micronaut

import io.micrometer.core.instrument.MeterRegistry
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton
import java.util.concurrent.atomic.AtomicInteger

@Singleton
class MicroserviceBooksNumberService {
    private final BookService bookService
    private final def checks
    private final def time
    private final AtomicInteger latest = new AtomicInteger()

    MicroserviceBooksNumberService(BookService bookService, MeterRegistry registry) {
        this.bookService = bookService
        checks = registry.counter('microserviceBooksNumber.checks')
        time = registry.timer('microserviceBooksNumber.time')
        registry.gauge('microserviceBooksNumber.latest', latest)
    }

    @Scheduled(fixedRate = '${customMetrics.updateFrequency:1h}', initialDelay = '${customMetrics.initialDelay:0s}')
    void updateNumber() {
        time.record {
            latest.set(bookService.findAll().count { it.name.toLowerCase().contains('microservice') })
            checks.increment()
        }
    }
}
