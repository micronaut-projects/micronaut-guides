package example.micronaut;

import io.micronaut.context.annotation.Property;
import io.micronaut.email.Email;
import io.micronaut.email.EmailException;
import io.micronaut.email.TransactionalEmailSender;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.annotation.MockBean;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.mail.Message;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.function.Consumer;

import static io.micronaut.email.BodyType.HTML;
import static io.micronaut.http.HttpStatus.ACCEPTED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Property(name = "FROM_EMAIL", value = "bob@micronaut.example")
@Property(name = "FROM_PASSWORD", value = "example-password")
@Property(name = "FROM_NAME", value = "Micronaut Email")
@MicronautTest
class EmailControllerTest {

    @Inject
    @Client("/")
    HttpClient client;

    private Email sentEmail;

    @Test
    void sendsAnEmail() {
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST("/email/send", Map.of("to", "alice@micronaut.example")));

        assertEquals(ACCEPTED, response.status());
        assertNotNull(sentEmail);
        assertEquals("bob@micronaut.example", sentEmail.getFrom().getEmail());
        assertEquals("Micronaut Email", sentEmail.getFrom().getName());
        assertEquals(1, sentEmail.getTo().size());
        assertEquals("alice@micronaut.example", sentEmail.getTo().iterator().next().getEmail());
        assertEquals("Sending email with Jakarta Mail is Fun", sentEmail.getSubject());
        assertNotNull(sentEmail.getBody());
        assertEquals("and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>",
                sentEmail.getBody().get(HTML).orElseThrow());
    }

    @MockBean(TransactionalEmailSender.class)
    @Named("mock")
    TransactionalEmailSender<Message, Void> mockSender() {
        return new TransactionalEmailSender<>() {
            @Override
            public String getName() {
                return "mock";
            }

            @Override
            public Void send(Email email, Consumer<Message> emailRequest) throws EmailException {
                sentEmail = email;
                return null;
            }
        };
    }
}
