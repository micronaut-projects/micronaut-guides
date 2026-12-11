/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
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

@Property(name = "FROM_EMAIL", value = "bob@micronaut.example") // <1>
@Property(name = "FROM_PASSWORD", value = "example-password")
@Property(name = "FROM_NAME", value = "Micronaut Email")
@Property(name = "email.demo-recipient", value = "alice@micronaut.example")
@MicronautTest // <2>
class EmailControllerTest(@Client("/") private val client: HttpClient) { // <3>

    private lateinit var sentEmail: Email

    @Test
    fun sendsAnEmail() {
        val response: HttpResponse<*> = client.toBlocking().exchange<String, Any>(
            HttpRequest.POST("/email/send", "")) // <4>

        assertEquals(ACCEPTED, response.status())
        val email = sentEmail
        assertNotNull(email) // <5>
        assertEquals("bob@micronaut.example", email.from.email)
        assertEquals("Micronaut Email", email.from.name)
        assertEquals(1, email.to!!.size)
        assertEquals("alice@micronaut.example", email.to!!.first().email)
        assertEquals("Sending email with Jakarta Mail is Fun", email.subject)
        assertEquals("and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>",
            email.body!![HTML].orElseThrow())
    }

    @MockBean(TransactionalEmailSender::class) // <6>
    @Named("mock")
    fun mockSender(): TransactionalEmailSender<Message, Unit> = object : TransactionalEmailSender<Message, Unit> {
        override fun getName() = "mock"

        override fun send(@Valid email: Email, emailRequest: Consumer<Message>) {
            sentEmail = email // <7>
        }
    }
}
