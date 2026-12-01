package example.micronaut

import io.micronaut.context.annotation.Property
import io.micronaut.email.BodyType.HTML
import io.micronaut.email.Email
import io.micronaut.email.TransactionalEmailSender
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus.ACCEPTED
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Named
import jakarta.mail.Message
import jakarta.validation.Valid
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.util.function.Consumer

@Property(name = "FROM_EMAIL", value = "bob@micronaut.example")
@Property(name = "FROM_PASSWORD", value = "example-password")
@Property(name = "FROM_NAME", value = "Micronaut Email")
@MicronautTest
class EmailControllerTest(@Client("/") private val client: HttpClient) {

    private lateinit var sentEmail: Email

    @Test
    fun sendsAnEmail() {
        val response: HttpResponse<*> = client.toBlocking().exchange<Map<String, String>, Any>(
            HttpRequest.POST("/email/send", mapOf("to" to "alice@micronaut.example")))

        assertEquals(ACCEPTED, response.status())
        val email = sentEmail
        assertNotNull(email)
        assertEquals("bob@micronaut.example", email.from.email)
        assertEquals("Micronaut Email", email.from.name)
        assertEquals(1, email.to!!.size)
        assertEquals("alice@micronaut.example", email.to!!.first().email)
        assertEquals("Sending email with Jakarta Mail is Fun", email.subject)
        assertEquals("and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>",
            email.body!![HTML].orElseThrow())
    }

    @MockBean(TransactionalEmailSender::class)
    @Named("mock")
    fun mockSender(): TransactionalEmailSender<Message, Unit> = object : TransactionalEmailSender<Message, Unit> {
        override fun getName() = "mock"

        override fun send(@Valid email: Email, emailRequest: Consumer<Message>) {
            sentEmail = email
        }
    }
}
