from jakarta.inject import Singleton

from .book import Book


@Singleton
class BookService:
    def __init__(self) -> None:
        self.books = [
            Book("9781491950357", "Building Microservices"),
            Book("9781680502398", "Release It!"),
            Book("9780321601919", "Continuous Delivery"),
            Book("9781617294549", "Microservices Patterns"),
        ]

    def findAll(self) -> list[Book]:
        return self.books

    def findByIsbn(self, isbn: str) -> Book | None:
        return next((book for book in self.books if book.isbn == isbn), None)
