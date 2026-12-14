from typing import Annotated

import java
from io.opentelemetry.instrumentation.annotations import SpanAttribute, WithSpan
from jakarta.inject import Singleton

from .warehouse_client import WarehouseClient


Span = java.type("io.opentelemetry.api.trace.Span")
Tracer = java.type("io.opentelemetry.api.trace.Tracer")


@Singleton
class InventoryService:
    def __init__(self, tracer: Tracer, warehouse: WarehouseClient):  # <1>
        self.tracer = tracer
        self.warehouse = warehouse
        self.inventory = {"laptop": 4, "desktop": 2, "monitor": 11}
        self.store_name = "my_store"

    def get_product_names(self) -> list[str]:
        return list(self.inventory.keys())

    @WithSpan("stock-counts")  # <2>
    def get_stock_counts(self, item: Annotated[str, SpanAttribute("inventory.item")]) -> dict[str, int]:  # <3>
        counts: dict[str, int] = {}
        if item in self.inventory:
            count = self.inventory[item]
            counts["store"] = count
            if count < 10:
                counts["warehouse"] = self.in_warehouse(self.store_name, item)
        return counts

    def in_warehouse(self, store: str, item: str) -> int:
        Span.current().setAttribute("inventory.store-name", store)  # <4>
        return self.warehouse.get_item_count(store, self.get_upc(item))

    def order(self, item: str, count: int) -> None:
        span = self.tracer.spanBuilder("warehouse-order").setAttribute("item", item).setAttribute("count", count).startSpan()  # <5>
        try:
            self.warehouse.order({
                "store": self.store_name,
                "product": item,
                "amount": count,
                "upc": self.get_upc(item),
            })
            if item in self.inventory:
                count += self.inventory[item]
            self.inventory[item] = count
        finally:
            span.end()

    @staticmethod
    def get_upc(item: str) -> int:
        return abs(hash(item))
