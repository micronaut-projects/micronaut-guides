package example.micronaut;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micronaut.scheduling.annotation.Scheduled;
import jakarta.inject.Singleton;
import java.util.concurrent.atomic.AtomicInteger;

@Singleton
public class MicroserviceBooksNumberService {
    private final BookService bookService;
    private final Counter checks;
    private final Timer time;
    private final AtomicInteger latest = new AtomicInteger();

    MicroserviceBooksNumberService(BookService bookService, MeterRegistry registry) {
        this.bookService = bookService;
        this.checks = registry.counter("microserviceBooksNumber.checks");
        this.time = registry.timer("microserviceBooksNumber.time");
        registry.gauge("microserviceBooksNumber.latest", latest);
    }

    @Scheduled(fixedRate = "${customMetrics.updateFrequency:1h}", initialDelay = "${customMetrics.initialDelay:0s}")
    public void updateNumber() {
        time.record(() -> {
            long count = bookService.findAll().stream()
                .filter(book -> book.name().toLowerCase().contains("microservice"))
                .count();
            latest.set((int) count);
            checks.increment();
        });
    }
}
