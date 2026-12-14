package example.micronaut

import jakarta.annotation.PostConstruct
import jakarta.inject.Singleton

@Singleton
class BookService {
    private lateinit var books: List<Book>

    @PostConstruct
    fun initialize() {
        books = listOf(
            Book("9781491950357", "Building Microservices"),
            Book("9781680502398", "Release It!"),
            Book("9780321601919", "Continuous Delivery"),
            Book("9781617294549", "Microservices Patterns")
        )
    }

    fun findAll(): List<Book> = books
    fun findByIsbn(isbn: String): Book? = books.find { it.isbn == isbn }
}
