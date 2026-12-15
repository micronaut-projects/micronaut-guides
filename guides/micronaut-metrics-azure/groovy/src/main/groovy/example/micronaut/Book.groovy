package example.micronaut

import io.micronaut.serde.annotation.Serdeable

@Serdeable
class Book {
    String isbn
    String name

    Book(String isbn, String name) {
        this.isbn = isbn
        this.name = name
    }
}
