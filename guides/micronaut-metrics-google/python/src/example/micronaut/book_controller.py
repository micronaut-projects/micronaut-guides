from micronaut.http.annotation import Controller, Get
from micrometer.core.annotation import Counted, Timed
from micronaut.scheduling import TaskExecutors
from micronaut.scheduling.annotation import ExecuteOn

from .book import Book
from .book_repository import BookRepository


@ExecuteOn(TaskExecutors.BLOCKING)
@Controller("/books")
class BookController:
    def __init__(self, book_repository: BookRepository) -> None:
        self.book_repository = book_repository

    @Get
    @Timed("books.index")
    def index(self) -> list[Book]:
        return self.book_repository.findAll()

    @Get("/{isbn}")
    @Counted("books.find")
    def findBook(self, isbn: str) -> Book | None:
        return self.book_repository.findByIsbn(isbn)
