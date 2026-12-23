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

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import io.micronaut.http.HttpRequest
import io.micronaut.http.MediaType
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory

@MicronautTest
class LogControllerTest(@Client("/") private val httpClient: HttpClient) {

    @Test
    fun postLogWritesThePostedMessage() {
        val message = "structured log payload"
        val logger = LoggerFactory.getLogger(LogController::class.java) as Logger
        val appender = ListAppender<ILoggingEvent>()
        appender.start()
        logger.addAppender(appender)

        try {
            httpClient.toBlocking().exchange<Map<String, String>, Any>(
                HttpRequest.POST("/log", mapOf("message" to message))
                    .contentType(MediaType.APPLICATION_JSON_TYPE)
            )

            assertTrue(appender.list.any { it.formattedMessage == message })
        } finally {
            logger.detachAppender(appender)
            appender.stop()
        }
    }
}
