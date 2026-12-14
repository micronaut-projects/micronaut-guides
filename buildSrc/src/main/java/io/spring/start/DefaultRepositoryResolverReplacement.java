package io.spring.start;

import io.micronaut.context.annotation.Replaces;
import io.micronaut.core.annotation.NonNull;
import io.micronaut.starter.application.generator.GeneratorContext;
import io.micronaut.starter.build.DefaultRepositoryResolver;
import io.micronaut.starter.build.MavenCentral;
import io.micronaut.starter.build.Repository;
import io.micronaut.starter.build.RepositoryResolver;
import io.micronaut.starter.build.S01SonatypeSnapshots;
import io.micronaut.starter.build.CentralSnapshotRepository;
import jakarta.inject.Singleton;

import java.util.List;

@Replaces(RepositoryResolver.class)
@Singleton
public class DefaultRepositoryResolverReplacement extends DefaultRepositoryResolver {

    @Override
    public @NonNull List<Repository> resolveRepositories(@NonNull GeneratorContext generatorContext) {
        List<Repository> result = super.resolveRepositories(generatorContext);
        // Generated guides resolve dependencies from Google's mirror of Maven Central instead of Maven Central
        result.replaceAll(r -> r instanceof MavenCentral ? new GoogleMavenCentral() : r);
        if (result.stream().noneMatch(r -> r instanceof S01SonatypeSnapshots)) {
            result.add(new S01SonatypeSnapshots());
        }
        if (result.stream().noneMatch(r -> r instanceof CentralSnapshotRepository)) {
            result.add(new CentralSnapshotRepository());
        }
        return result;
    }
}
