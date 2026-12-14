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
import io.micronaut.http.HttpHeaders
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.MediaType
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.http.client.multipart.MultipartBody
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.nio.file.Files

@MicronautTest
@Property(name = "STORAGE_NAME", value = "teststorage")
class ProfilePicturesControllerTest(@param:Client("/") private val httpClient: HttpClient) {

    @Test
    fun uploadDownloadDeleteRoundTrip() {
        val content = "profile-picture-bytes".toByteArray()
        val path = Files.createTempFile("profile-picture", ".jpg")
        Files.write(path, content)
        val body = MultipartBody.builder()
            .addPart("fileUpload", path.fileName.toString(), MediaType.IMAGE_JPEG_TYPE, path.toFile())
            .build()
        val uri = "${ProfilePicturesController.PREFIX}/alvaro"
        val client = httpClient.toBlocking()

        val uploaded = client.exchange(
            HttpRequest.POST<Any>(uri, body).contentType(MediaType.MULTIPART_FORM_DATA_TYPE),
            String::class.java
        )

        assertEquals(HttpStatus.CREATED, uploaded.status)
        assertEquals("test-etag", uploaded.headers.get(HttpHeaders.ETAG))
        val location = requireNotNull(uploaded.headers.get(HttpHeaders.LOCATION))
        assertEquals(uri, java.net.URI(location).path)

        val downloaded = client.retrieve(location, ByteArray::class.java)
        assertArrayEquals(content, downloaded)

        val deleted = client.exchange(HttpRequest.DELETE<Any>(location), String::class.java)
        assertEquals(HttpStatus.NO_CONTENT, deleted.status)

        val missing = assertThrows(HttpClientResponseException::class.java) {
            client.exchange(HttpRequest.GET<Any>(location), String::class.java)
        }
        assertEquals(HttpStatus.NOT_FOUND, missing.status)
    }
}
