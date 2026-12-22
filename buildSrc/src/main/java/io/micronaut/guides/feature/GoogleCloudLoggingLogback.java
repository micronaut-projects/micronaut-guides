package io.micronaut.guides.feature;

import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.dependencies.Dependency;
import jakarta.inject.Singleton;

/** Adds the Google Cloud Logback appender to generated guide projects. */
@Singleton
public class GoogleCloudLoggingLogback extends AbstractFeature {

    public GoogleCloudLoggingLogback() {
        super("google-cloud-logging-logback");
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        generatorContext.addDependency(Dependency.builder()
                .groupId("com.google.cloud")
                .artifactId("google-cloud-logging-logback")
                .version("0.155.0-alpha")
                .compile());
    }
}
