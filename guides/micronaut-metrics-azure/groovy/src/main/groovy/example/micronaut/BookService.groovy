package example.micronaut

import jakarta.annotation.PostConstruct
import jakarta.inject.Singleton
import java.util.Optional

@Singleton
class BookService {
    private List<Book> books

    @PostConstruct
    void initialize() {
        books = [
            new Book('9781491950357', 'Building Microservices'),
            new Book('9781680502398', 'Release It!'),
            new Book('9780321601919', 'Continuous Delivery'),
            new Book('9781617294549', 'Microservices Patterns')
        ]
    }

    List<Book> findAll() { books }
    Optional<Book> findByIsbn(String isbn) { Optional.ofNullable(books.find { it.isbn == isbn }) }
}
