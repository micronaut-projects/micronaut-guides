from abc import ABC, abstractmethod
from typing import Annotated

from io.opentelemetry.instrumentation.annotations import WithSpan, SpanAttribute
from micronaut.http.annotation import Get, Post, QueryValue
from micronaut.http.client.annotation import Client


@Client("/warehouse")  # <1>
class WarehouseClient(ABC):

    @Post("/order")
    @WithSpan
    @abstractmethod
    def order(self, json: dict[str, object]) -> None:
        ...

    @Get("/count")
    @abstractmethod
    def get_item_count(
        self,
        store: Annotated[str, QueryValue],
        upc: Annotated[int, QueryValue, SpanAttribute],
    ) -> int:
        ...
