from java.net import URI
from micronaut.http import HttpResponse
from micronaut.http.annotation import Controller, Get


@Controller  # <1>
class HomeController:

    @Get  # <2>
    def index(self) -> HttpResponse:
        return HttpResponse.seeOther(URI("/contacts"))  # <3>
