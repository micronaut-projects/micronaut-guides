package example.micronaut;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;
import java.util.List;
import java.util.Optional;

@Singleton
public class BookService {
    private List<Book> books;

    @PostConstruct
    void initialize() {
        books = List.of(
            new Book("9781491950357", "Building Microservices"),
            new Book("9781680502398", "Release It!"),
            new Book("9780321601919", "Continuous Delivery"),
            new Book("9781617294549", "Microservices Patterns")
        );
    }

    public List<Book> findAll() { return books; }
    public Optional<Book> findByIsbn(String isbn) {
        return books.stream().filter(book -> book.isbn().equals(isbn)).findFirst();
    }
}
