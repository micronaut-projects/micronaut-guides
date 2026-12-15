from micronaut.data.jdbc.annotation import JdbcRepository
from micronaut.data.model.query.builder.sql import Dialect
from micronaut.data.repository import CrudRepository

from .book import Book


@JdbcRepository(dialect=Dialect.MYSQL)
class BookRepository(CrudRepository[Book, int]):
    def findByIsbn(self, isbn: str) -> Book | None: ...
