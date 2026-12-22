package example.micronaut

import groovy.util.logging.Slf4j
import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post

@Slf4j('LOG')
@Controller
class LogController {
    @Post('/log')
    void log(@Body Map<String, String> body) {
        LOG.info(body.get('message'))
    }
}
