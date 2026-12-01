package example.micronaut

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

import static io.micronaut.email.BodyType.HTML

@ExecuteOn(TaskExecutors.BLOCKING)
@Controller('/email')
class EmailController {

    private final EmailSender<Message, Void> emailSender

    EmailController(EmailSender<Message, Void> emailSender) {
        this.emailSender = emailSender
    }

    @Post('/send')
    HttpResponse<?> send(@Body('to') String to) {
        try {
            emailSender.send(Email.builder()
                    .to(to)
                    .subject('Sending email with Jakarta Mail is Fun')
                    .body('and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>', HTML))
        } catch (EmailException ignored) {
            return HttpResponse.unprocessableEntity()
        }

        HttpResponse.accepted()
    }
}
