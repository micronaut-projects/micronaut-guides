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
package example.micronaut;

import io.micronaut.context.annotation.Replaces;
import io.micronaut.context.annotation.Requires;
import io.micronaut.objectstorage.ObjectStorageEntry;
import io.micronaut.objectstorage.ObjectStorageOperations;
import io.micronaut.objectstorage.azure.AzureBlobStorageOperations;
import io.micronaut.objectstorage.request.UploadRequest;
import io.micronaut.objectstorage.response.UploadResponse;
import jakarta.inject.Singleton;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Singleton
@Requires(env = "test")
@Replaces(AzureBlobStorageOperations.class)
class InMemoryAzureBlobStorageOperations implements ObjectStorageOperations<Object, Object, Object> {

    private final Map<String, byte[]> blobs = new ConcurrentHashMap<>();

    @Override
    public UploadResponse<Object> upload(UploadRequest request) {
        try {
            blobs.put(request.getKey(), request.getInputStream().readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return UploadResponse.of(request.getKey(), "test-etag", null);
    }

    @Override
    public UploadResponse<Object> upload(UploadRequest request, Consumer<Object> options) {
        return upload(request);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <E extends ObjectStorageEntry<?>> Optional<E> retrieve(String key) {
        byte[] content = blobs.get(key);
        return content == null ? Optional.empty() : (Optional<E>) Optional.of(new StoredEntry(key, content));
    }

    @Override
    public Object delete(String key) {
        blobs.remove(key);
        return null;
    }

    private record StoredEntry(String key, byte[] content) implements ObjectStorageEntry<Object> {
        @Override public String getKey() { return key; }
        @Override public InputStream getInputStream() { return new ByteArrayInputStream(content); }
        @Override public Object getNativeEntry() { return null; }
    }
}
