from micronaut.http import MediaType
from micronaut.http.annotation import Controller, Get, Produces
from micronaut.views import View

from .contact_repository import ContactRepository


@Controller("/contacts")  # <1>
class ContactController:

    def __init__(self, contact_repository: ContactRepository):  # <2>
        self.contact_repository = contact_repository

    @Produces(MediaType.TEXT_HTML)  # <3>
    @View("contacts/list.html")  # <4>
    @Get  # <5>
    def list(self) -> dict[str, object]:
        return {"contacts": self.contact_repository.find_all()}
