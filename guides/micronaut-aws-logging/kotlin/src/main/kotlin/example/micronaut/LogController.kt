package example.micronaut

import io.micronaut.http.annotation.Body
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Post
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Controller
class LogController {
    @Post("/log")
    fun log(@Body body: Map<String, String>) {
        LOG.info(body.getValue("message"))
    }

    companion object {
        private val LOG: Logger = LoggerFactory.getLogger(LogController::class.java)
    }
}
