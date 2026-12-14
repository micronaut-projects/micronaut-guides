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
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.MediaType
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.http.client.multipart.MultipartBody
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import spock.lang.Specification

import java.nio.file.Files
import java.util.Arrays

@MicronautTest
@Property(name = "STORAGE_NAME", value = "teststorage")
class ProfilePicturesControllerSpec extends Specification {

    @Inject
    @Client('/')
    HttpClient httpClient

    void "profile picture upload, download, and delete work"() {
        given:
        byte[] content = "profile-picture-bytes".bytes
        def path = Files.createTempFile("profile-picture", ".jpg")
        Files.write(path, content)
        def body = MultipartBody.builder()
                .addPart("fileUpload", path.fileName.toString(), MediaType.IMAGE_JPEG_TYPE, path.toFile())
                .build()
        String uri = "${ProfilePicturesController.PREFIX}/alvaro"
        def client = httpClient.toBlocking()

        when:
        def uploaded = client.exchange(
                HttpRequest.POST(uri, body).contentType(MediaType.MULTIPART_FORM_DATA_TYPE), String)

        then:
        uploaded.status == HttpStatus.CREATED
        uploaded.header("ETag") == "test-etag"
        String location = uploaded.header("Location")
        location
        new URI(location).path == uri

        when:
        byte[] downloaded = client.retrieve(location, byte[])

        then:
        assert Arrays.equals(content, downloaded)

        when:
        def deleted = client.exchange(HttpRequest.DELETE(location), String)

        then:
        deleted.status == HttpStatus.NO_CONTENT

        when:
        client.exchange(HttpRequest.GET(location), String)

        then:
        def missing = thrown(HttpClientResponseException)
        missing.status == HttpStatus.NOT_FOUND
    }
}
