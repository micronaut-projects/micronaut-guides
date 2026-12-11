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

@Property(name = 'FROM_EMAIL', value = 'bob@micronaut.example') // <1>
@Property(name = 'FROM_PASSWORD', value = 'example-password')
@Property(name = 'FROM_NAME', value = 'Micronaut Email')
@Property(name = 'email.demo-recipient', value = 'alice@micronaut.example')
@MicronautTest // <2>
class EmailControllerSpec extends Specification {

    @Inject
    @Client('/')
    HttpClient client // <3>

    Email sentEmail

    void 'sends an email'() {
        when:
        HttpResponse<?> response = client.toBlocking().exchange(
                HttpRequest.POST('/email/send', '')) // <4>

        then:
        ACCEPTED == response.status()
        sentEmail.from.email == 'bob@micronaut.example' // <5>
        sentEmail.from.name == 'Micronaut Email'
        sentEmail.to.size() == 1
        sentEmail.to.first().email == 'alice@micronaut.example'
        sentEmail.subject == 'Sending email with Jakarta Mail is Fun'
        sentEmail.body.get(HTML).orElseThrow() == 'and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>'
    }

    @MockBean(TransactionalEmailSender) // <6>
    @Named('mock')
    TransactionalEmailSender<Message, Void> mockSender() {
        new TransactionalEmailSender() {
            String getName() {
                'mock'
            }

            def send(Email email, Consumer emailRequest) {
                sentEmail = email // <7>
                return null
            }
        }
    }
}
