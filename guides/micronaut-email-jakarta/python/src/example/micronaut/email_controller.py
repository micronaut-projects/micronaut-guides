# Copyright 2017-2026 original authors
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
# https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

import java
from typing import Annotated

from micronaut.context.annotation import Value
from micronaut.http import HttpResponse
from micronaut.http.annotation import Controller, Post
from micronaut.scheduling import TaskExecutors
from micronaut.scheduling.annotation import ExecuteOn

Email = java.type("io.micronaut.email.Email")
EmailException = java.type("io.micronaut.email.EmailException")
EmailSender = java.type("io.micronaut.email.EmailSender")
BodyType = java.type("io.micronaut.email.BodyType")


@ExecuteOn(TaskExecutors.BLOCKING)  # <1>
@Controller("/email")  # <2>
class EmailController:
    def __init__(
        self,
        email_sender: EmailSender,  # <3>
        recipient: Annotated[str, Value("${email.demo-recipient}")],  # <4>
    ):
        self.email_sender = email_sender
        self.recipient = recipient

    @Post("/send")  # <5>
    def send(self) -> HttpResponse:
        try:
            self.email_sender.send(  # <6>
                Email.builder()
                .to(self.recipient)
                .subject("Sending email with Jakarta Mail is Fun")
                .body(
                    "and <em>easy</em> to do anywhere with <strong>Micronaut Email</strong>",
                    BodyType.HTML,
                )
            )
        except EmailException:
            return HttpResponse.unprocessableEntity()  # <7>

        return HttpResponse.accepted()  # <8>
