import pytest
import requests

from pyronaut.test import MicronautTest, micronaut_test_fixture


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


def test_book_request_meters_and_latest_count(client, my_context):
    assert client.get("/books").status_code == 200
    assert client.get("/books/9781491950357").status_code == 200

    meter_registry = my_context["io.micrometer.core.instrument.MeterRegistry"]
    assert meter_registry.find("books.index").timer().count() == 1
    assert meter_registry.find("books.find").counter().count() == 1

    books_number_service = my_context["example.micronaut.MicroserviceBooksNumberService"]
    books_number_service.updateNumber()
    assert meter_registry.find("microserviceBooksNumber.latest").gauge().value() == 2.0
