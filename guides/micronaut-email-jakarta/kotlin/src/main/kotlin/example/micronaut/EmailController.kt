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

import io.micronaut.context.annotation.Value
import io.micronaut.email.BodyType.HTML
import io.micronaut.email.Email
import io.micronaut.email.EmailException
import io.micronaut.email.EmailSender
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
import jakarta.mail.Message

@ExecuteOn(TaskExecutors.BLOCKING) // <1>
@Controller("/email") // <2>
class EmailController(
    private val emailSender: EmailSender<Message, Unit>, // <3>
    @param:Value("\${email.demo-recipient}") private val recipient: String // <4>
) {

    @Post("/send") // <5>
    fun send(): HttpResponse<*> {
        return try {
            emailSender.send(Email.builder() // <6>
                .to(recipient)
                .subject("Sending email with Jakarta Mail is Fun")
                .body("and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>", HTML))
            HttpResponse.accepted<Any>() // <8>
        } catch (ignored: EmailException) {
            HttpResponse.unprocessableEntity<Any>() // <7>
        }
    }
}
