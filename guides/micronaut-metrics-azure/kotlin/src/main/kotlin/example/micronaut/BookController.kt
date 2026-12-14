package example.micronaut

import io.micrometer.core.annotation.Counted
import io.micrometer.core.annotation.Timed
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get

@Controller("/books")
open class BookController(private val bookService: BookService) {
    @Get
    @Timed("books.index")
    open fun index(): List<Book> = bookService.findAll()

    @Get("/{isbn}")
    @Counted("books.find")
    open fun findBook(isbn: String): Book? = bookService.findByIsbn(isbn)
}
