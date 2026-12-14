import java

from jakarta.inject import Singleton
from micrometer.core.instrument import MeterRegistry
from micronaut.scheduling.annotation import Scheduled

from .book_repository import BookRepository

AtomicInteger = java.type("java.util.concurrent.atomic.AtomicInteger")
Timer = java.type("io.micrometer.core.instrument.Timer")


@Singleton
class MicroserviceBooksNumberService:
    def __init__(self, book_repository: BookRepository, registry: MeterRegistry) -> None:
        self.book_repository = book_repository
        self.registry = registry
        self.checks = registry.counter("microserviceBooksNumber.checks")
        self.time = registry.timer("microserviceBooksNumber.time")
        self.latest = AtomicInteger(0)
        registry.gauge("microserviceBooksNumber.latest", self.latest)

    @Scheduled(fixedRate="${customMetrics.updateFrequency:1h}", initialDelay="${customMetrics.initialDelay:0s}")
    def updateNumber(self) -> None:
        sample = Timer.start(self.registry)
        try:
            count = sum("microservice" in book.name.lower() for book in self.book_repository.findAll())
            self.latest.set(count)
            self.checks.increment()
        finally:
            sample.stop(self.time)
