package example.micronaut

import groovy.transform.Canonical
import groovy.transform.CompileStatic
import io.micronaut.core.annotation.NonNull
import io.micronaut.core.annotation.Nullable
import io.micronaut.serde.annotation.Serdeable
import jakarta.validation.constraints.NotBlank

@Canonical
@CompileStatic
@Serdeable // <1>
class Contact {

    @NonNull
    @NotBlank // <2>
    String firstName

    @NonNull
    @NotBlank
    String lastName

    @Nullable // <3>
    String company
}
