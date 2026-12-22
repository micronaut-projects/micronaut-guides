import java
import pytest
import requests
from pyronaut.test import MicronautTest, micronaut_test_fixture

ListAppender = java.type("ch.qos.logback.core.read.ListAppender")
LoggerFactory = java.type("org.slf4j.LoggerFactory")


@pytest.fixture
def my_context(request):
    fixture = micronaut_test_fixture(
        request,
        MicronautTest(environments=["test"], transactional=False),
    )
    yield fixture
    fixture.stop()


@pytest.fixture
def client(my_context):
    return requests.with_context(my_context)


def formatted_messages(appender) -> set[str]:
    return {
        appender.list.get(index).getFormattedMessage()
        for index in range(appender.list.size())
    }


def test_post_log_writes_the_posted_message(client):
    message = "structured log payload"
    appender = ListAppender()
    logger = LoggerFactory.getLogger("example.micronaut.LogController")
    appender.start()
    logger.addAppender(appender)

    try:
        response = client.post("/log", json={"message": message})

        assert 200 <= response.status_code < 300
        assert message in formatted_messages(appender)
    finally:
        logger.detachAppender(appender)
        appender.stop()
