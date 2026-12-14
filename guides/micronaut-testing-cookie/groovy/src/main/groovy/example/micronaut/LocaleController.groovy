package example.micronaut

import groovy.transform.CompileStatic
import io.micronaut.http.HttpResponse
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Consumes
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post
import io.micronaut.http.cookie.Cookie
import jakarta.validation.constraints.NotBlank

@CompileStatic
@Controller("/locale") // <1>
class LocaleController {

    private static final URI HOME = URI.create("/")
    private static final String COOKIE_NAME = "locale"

    @Consumes(MediaType.APPLICATION_FORM_URLENCODED) // <2>
    @Post // <3>
    HttpResponse<?> changeLocale(@Body("locale") @NotBlank String locale) {
        HttpResponse.seeOther(HOME)
                .cookie(Cookie.of(COOKIE_NAME, locale)) // <4>
    }
}
