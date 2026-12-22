package io.micronaut.guides.feature;

import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.dependencies.Dependency;
import jakarta.inject.Singleton;

import static io.micronaut.starter.build.dependencies.Scope.COMPILE;

/** Adds the OCI logging appender and its direct runtime dependencies. */
@Singleton
public class OciCloudLogging extends AbstractFeature {

    public OciCloudLogging() {
        super("oci-cloud-logging");
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        addDependency(generatorContext, "io.micronaut.oraclecloud", "micronaut-oraclecloud-logging", null);
        addDependency(generatorContext, "io.micronaut.oraclecloud", "micronaut-oraclecloud-httpclient-netty", null);
        addDependency(generatorContext, "ch.qos.logback.contrib", "logback-jackson", "0.1.5");
        addDependency(generatorContext, "ch.qos.logback.contrib", "logback-json-classic", "0.1.5");
    }

    private static void addDependency(GeneratorContext generatorContext, String groupId, String artifactId, String version) {
        Dependency.Builder dependency = Dependency.builder()
                .groupId(groupId)
                .artifactId(artifactId)
                .scope(COMPILE);
        if (version != null) {
            dependency.version(version);
        }
        generatorContext.addDependency(dependency.build());
    }
}
