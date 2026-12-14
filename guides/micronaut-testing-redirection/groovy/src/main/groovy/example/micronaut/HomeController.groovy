package example.micronaut

import groovy.transform.CompileStatic
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get

@CompileStatic
@Controller // <1>
class HomeController {

    private static final URI CONTACTS = URI.create("/contacts")

    @Get // <2>
    HttpResponse<?> index() {
        HttpResponse.seeOther(CONTACTS) // <3>
    }
}
