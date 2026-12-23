from typing import Annotated

from micronaut.http.annotation import Body, Controller, Post
from org.slf4j import LoggerFactory

LOG = LoggerFactory.getLogger("example.micronaut.LogController")


@Controller
class LogController:
    @Post("/log")
    def log(self, body: Annotated[dict[str, str], Body]) -> None:
        LOG.info(body["message"])
