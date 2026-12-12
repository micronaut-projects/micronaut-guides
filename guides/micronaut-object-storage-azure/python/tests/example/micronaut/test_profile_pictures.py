import java
import pytest
import requests

from jakarta.inject import Singleton
from micronaut.context.annotation import Replaces, Requires
from pyronaut.test import MicronautTest, micronaut_test_fixture

ObjectStorageOperations = java.type("io.micronaut.objectstorage.ObjectStorageOperations")
ObjectStorageEntry = java.type("io.micronaut.objectstorage.ObjectStorageEntry")
AzureBlobStorageOperations = java.type("io.micronaut.objectstorage.azure.AzureBlobStorageOperations")
UploadResponse = java.type("io.micronaut.objectstorage.response.UploadResponse")
ByteArrayInputStream = java.type("java.io.ByteArrayInputStream")
ByteArrayOutputStream = java.type("java.io.ByteArrayOutputStream")
Optional = java.type("java.util.Optional")


@Singleton
@Requires(env="test")
@Replaces(AzureBlobStorageOperations)
class InMemoryAzureBlobStorageOperations(ObjectStorageOperations):
    def __init__(self):
        self.blobs = {}

    def upload(self, request, request_consumer=None):
        content = ByteArrayOutputStream()
        request.getInputStream().transferTo(content)
        self.blobs[request.getKey()] = content.toByteArray()
        return UploadResponse.of(request.getKey(), "test-etag", None)

    def retrieve(self, key):
        content = self.blobs.get(key)
        if content is None:
            return Optional.empty()
        return Optional.of(StoredObject(key, content))

    def delete(self, key):
        self.blobs.pop(key, None)


class StoredObject(ObjectStorageEntry):
    def __init__(self, key, content):
        self.key = key
        self.content = content

    def getKey(self):
        return self.key

    def getInputStream(self):
        return ByteArrayInputStream(self.content)

    def getNativeEntry(self):
        return None


@pytest.fixture
def my_context(request):
    fixture = micronaut_test_fixture(
        request,
        MicronautTest(
            environments=["test"],
            transactional=False,
            properties={"STORAGE_NAME": "teststorage", "CONTAINER_NAME": "profile-pictures"},
        ),
    )
    yield fixture
    fixture.stop()


@pytest.fixture
def client(my_context):
    return requests.with_context(my_context)


def test_profile_picture_upload_download_and_delete(client):
    content = b"profile-picture-bytes"
    response = client.post(
        "/pictures/alvaro",
        files={"fileUpload": ("profile.jpg", content, "image/jpeg")},
    )

    assert response.status_code == 201, response.text
    assert response.headers["ETag"] == "test-etag"
    location = response.headers["Location"]
    assert location.endswith("/pictures/alvaro")

    downloaded = client.get(location)
    assert downloaded.status_code == 200
    assert downloaded.content == content

    deleted = client.delete(location)
    assert deleted.status_code == 204
    assert client.get(location).status_code == 404
