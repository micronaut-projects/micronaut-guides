package example.micronaut

import io.micronaut.context.annotation.Property
import io.micronaut.email.Email
import io.micronaut.email.TransactionalEmailSender
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import jakarta.inject.Named
import jakarta.mail.Message
import spock.lang.Specification

import java.util.function.Consumer

import static io.micronaut.email.BodyType.HTML
import static io.micronaut.http.HttpStatus.ACCEPTED

@Property(name = 'FROM_EMAIL', value = 'bob@micronaut.example')
@Property(name = 'FROM_PASSWORD', value = 'example-password')
@Property(name = 'FROM_NAME', value = 'Micronaut Email')
@MicronautTest
class EmailControllerSpec extends Specification {

    @Inject
    @Client('/')
    HttpClient client

    Email sentEmail

    void 'sends an email'() {
        when:
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST('/email/send', [to: 'alice@micronaut.example']))

        then:
        ACCEPTED == response.status()
        sentEmail.from.email == 'bob@micronaut.example'
        sentEmail.from.name == 'Micronaut Email'
        sentEmail.to.size() == 1
        sentEmail.to.first().email == 'alice@micronaut.example'
        sentEmail.subject == 'Sending email with Jakarta Mail is Fun'
        sentEmail.body.get(HTML).orElseThrow() == 'and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>'
    }

    @MockBean(TransactionalEmailSender)
    @Named('mock')
    TransactionalEmailSender<Message, Void> mockSender() {
        new TransactionalEmailSender() {
            String getName() {
                'mock'
            }

            def send(Email email, Consumer emailRequest) {
                sentEmail = email
                return null
            }
        }
    }
}
