package example.micronaut

import io.micronaut.email.BodyType.HTML
import io.micronaut.email.Email
import io.micronaut.email.EmailException
import io.micronaut.email.EmailSender
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
import jakarta.mail.Message

@ExecuteOn(TaskExecutors.BLOCKING)
@Controller("/email")
class EmailController(private val emailSender: EmailSender<Message, Unit>) {

    @Post("/send")
    fun send(@Body("to") to: String): HttpResponse<*> {
        return try {
            emailSender.send(Email.builder()
                .to(to)
                .subject("Sending email with Jakarta Mail is Fun")
                .body("and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>", HTML))
            HttpResponse.accepted<Any>()
        } catch (ignored: EmailException) {
            HttpResponse.unprocessableEntity<Any>()
        }
    }
}
