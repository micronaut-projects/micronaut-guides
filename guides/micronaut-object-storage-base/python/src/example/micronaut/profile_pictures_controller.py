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

#tag::imports[]
import java

from micronaut.http import HttpRequest, HttpResponse
from micronaut.http import HttpStatus
from micronaut.http.annotation import Controller, Delete, Get, Post, Status
from micronaut.scheduling import TaskExecutors
from micronaut.scheduling.annotation import ExecuteOn

from example.micronaut.profile_pictures_api import ProfilePicturesApi

CompletedFileUpload = java.type("io.micronaut.http.multipart.CompletedFileUpload")
HttpHeaders = java.type("io.micronaut.http.HttpHeaders")
HttpHostResolver = java.type("io.micronaut.http.server.util.HttpHostResolver")
MediaType = java.type("io.micronaut.http.MediaType")
ObjectStorageEntry = java.type("io.micronaut.objectstorage.ObjectStorageEntry")
ObjectStorageOperations = java.type("io.micronaut.objectstorage.ObjectStorageOperations")
StreamedFile = java.type("io.micronaut.http.server.types.files.StreamedFile")
UploadRequest = java.type("io.micronaut.objectstorage.request.UploadRequest")
UriBuilder = java.type("io.micronaut.http.uri.UriBuilder")
IMAGE_JPEG_TYPE = MediaType.IMAGE_JPEG_TYPE
#end::imports[]

#tag::begin-class[]
@Controller("/pictures")  # <1>
@ExecuteOn(TaskExecutors.BLOCKING)  # <2>
class ProfilePicturesController(ProfilePicturesApi):
    PREFIX = "/pictures"

    def __init__(
        self, object_storage: ObjectStorageOperations, http_host_resolver: HttpHostResolver
    ):
        self.object_storage = object_storage  # <3>
        self.http_host_resolver = http_host_resolver  # <4>
#end::begin-class[]

    #tag::upload[]
    @Post(uri="/{userId}", consumes=MediaType.MULTIPART_FORM_DATA)
    def upload(
        self, fileUpload: CompletedFileUpload, userId: str, request: HttpRequest
    ) -> HttpResponse:
        key = self.build_key(userId)  # <1>
        object_storage_upload = UploadRequest.fromCompletedFileUpload(fileUpload, key)  # <2>
        upload_response = self.object_storage.upload(object_storage_upload)  # <3>
        location = (
            UriBuilder.of(self.http_host_resolver.resolve(request))
            .path(self.PREFIX)
            .path(userId)
            .build()
        )
        created_response = HttpResponse.created(location)  # <4>
        return created_response.header(HttpHeaders.ETAG, upload_response.getETag())  # <5>

    @staticmethod
    def build_key(userId: str) -> str:
        return f"{userId}.jpg"
    #end::upload[]

    #tag::download[]
    @Get("/{userId}")
    def download(self, userId: str) -> HttpResponse:
        entry = self.object_storage.retrieve(self.build_key(userId))  # <1>
        if not entry.isPresent():
            return HttpResponse.notFound()

        stored_object = entry.get()
        file = StreamedFile(stored_object.getInputStream(), IMAGE_JPEG_TYPE).attach(
            stored_object.getKey()
        )  # <2>
        response = HttpResponse.ok()
        file.process(response)
        return response.body(file)
    #end::download[]

    #tag::delete[]
    @Delete("/{userId}")
    @Status(HttpStatus.NO_CONTENT)
    def delete(self, userId: str) -> None:
        self.object_storage.delete(self.build_key(userId))
    #end::delete[]

#tag::end-class[]
    pass
#end::end-class[]
