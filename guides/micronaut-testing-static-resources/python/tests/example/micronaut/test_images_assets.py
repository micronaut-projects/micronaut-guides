PNG_SIGNATURE = b"\x89PNG\r\n\x1a\n"


def test_images_are_accessible(client):
    response = client.get("/assets/images/micronaut_stacked_black.png")  # <1>
    assert response.status_code == 200  # <2>
    assert response.content.startswith(PNG_SIGNATURE)  # <3>
