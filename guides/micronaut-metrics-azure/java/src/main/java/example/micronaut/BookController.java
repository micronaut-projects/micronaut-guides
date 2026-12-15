package example.micronaut;

import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import java.util.List;
import java.util.Optional;

@Controller("/books")
class BookController {
    private final BookService bookService;

    BookController(BookService bookService) { this.bookService = bookService; }

    @Get
    @Timed("books.index")
    List<Book> index() { return bookService.findAll(); }

    @Get("/{isbn}")
    @Counted("books.find")
    Optional<Book> findBook(String isbn) { return bookService.findByIsbn(isbn); }
}
