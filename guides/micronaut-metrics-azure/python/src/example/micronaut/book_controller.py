from micronaut.http.annotation import Controller, Get
from micrometer.core.annotation import Counted, Timed

from .book import Book
from .book_service import BookService


@Controller("/books")
class BookController:
    def __init__(self, book_service: BookService) -> None:
        self.book_service = book_service

    @Get
    @Timed("books.index")
    def index(self) -> list[Book]:
        return self.book_service.findAll()

    @Get("/{isbn}")
    @Counted("books.find")
    def findBook(self, isbn: str) -> Book | None:
        return self.book_service.findByIsbn(isbn)
