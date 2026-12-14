package example.micronaut

import io.micrometer.core.instrument.MeterRegistry
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton
import java.util.concurrent.atomic.AtomicInteger

@Singleton
class MicroserviceBooksNumberService {
    private final BookRepository bookRepository
    private final def checks
    private final def time
    private final AtomicInteger latest = new AtomicInteger()

    MicroserviceBooksNumberService(BookRepository bookRepository, MeterRegistry registry) {
        this.bookRepository = bookRepository
        checks = registry.counter('microserviceBooksNumber.checks')
        time = registry.timer('microserviceBooksNumber.time')
        registry.gauge('microserviceBooksNumber.latest', latest)
    }

    @Scheduled(fixedRate = '${customMetrics.updateFrequency:1h}', initialDelay = '${customMetrics.initialDelay:0s}')
    void updateNumber() {
        time.record {
            latest.set(bookRepository.findAll().count { it.name.toLowerCase().contains('microservice') })
            checks.increment()
        }
    }
}
