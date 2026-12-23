package io.micronaut.guides.feature;

import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.dependencies.Scope;
import jakarta.inject.Singleton;

/** Adds the gRPC Netty runtime used by the cloud logging appenders. */
@Singleton
public class CloudLoggingGrpcNetty extends AbstractFeature {

    public CloudLoggingGrpcNetty() {
        super("cloud-logging-grpc-netty", "grpc-netty", Scope.RUNTIME);
    }

    @Override
    public void apply(GeneratorContext generatorContext) {
        addDependencyWithoutLookup(generatorContext, "io.grpc");
    }
}
