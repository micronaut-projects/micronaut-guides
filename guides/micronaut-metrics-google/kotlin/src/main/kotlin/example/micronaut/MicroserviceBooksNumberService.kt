package example.micronaut

import io.micrometer.core.instrument.MeterRegistry
import io.micronaut.scheduling.annotation.Scheduled
import jakarta.inject.Singleton
import java.util.concurrent.atomic.AtomicInteger

@Singleton
class MicroserviceBooksNumberService(private val bookRepository: BookRepository, registry: MeterRegistry) {
    private val checks = registry.counter("microserviceBooksNumber.checks")
    private val time = registry.timer("microserviceBooksNumber.time")
    private val latest = AtomicInteger()

    init { registry.gauge("microserviceBooksNumber.latest", latest) }

    @Scheduled(fixedRate = "\${customMetrics.updateFrequency:1h}", initialDelay = "\${customMetrics.initialDelay:0s}")
    fun updateNumber() {
        time.record {
            latest.set(bookRepository.findAll().count { it.name.lowercase().contains("microservice") })
            checks.increment()
        }
    }
}
