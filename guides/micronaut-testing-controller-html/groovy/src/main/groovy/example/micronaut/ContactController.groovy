package example.micronaut

import groovy.transform.CompileStatic
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.Produces
import io.micronaut.views.View

@CompileStatic
@Controller("/contacts") // <1>
class ContactController {

    private final ContactRepository contactRepository

    ContactController(ContactRepository contactRepository) { // <2>
        this.contactRepository = contactRepository
    }

    @Produces(MediaType.TEXT_HTML) // <3>
    @View("contacts/list") // <4>
    @Get // <5>
    Map<String, Object> list() {
        [contacts: contactRepository.findAll()] as Map<String, Object>
    }
}
