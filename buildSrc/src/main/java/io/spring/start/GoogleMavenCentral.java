package io.spring.start;

import io.micronaut.core.annotation.NonNull;
import io.micronaut.starter.build.Repository;

/**
 * Google's mirror of Maven Central.
 * Remove in favour of {@code io.micronaut.starter.build.GoogleMavenCentral} once Micronaut Starter ships it.
 * @see <a href="https://storage-download.googleapis.com/maven-central/index.html">Google Maven Central mirror</a>
 */
public class GoogleMavenCentral implements Repository {
    @Override
    public @NonNull String getId() {
        return "google-maven-central";
    }

    @Override
    public @NonNull String getUrl() {
        return "https://maven-central.storage-download.googleapis.com/maven2/";
    }
}
