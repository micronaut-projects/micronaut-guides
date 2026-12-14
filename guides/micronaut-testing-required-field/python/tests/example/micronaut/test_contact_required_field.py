from jakarta.validation import Validator

from example.micronaut.contact import Contact


def has_first_name_violation(validator, contact: Contact) -> bool:
    return any(
        violation.getPropertyPath().toString() == "firstName"  # <1>
        for violation in validator.validate(contact)
    )


def test_first_name_cannot_be_blank(my_context):
    validator = my_context.getBean(Validator)  # <2>
    assert has_first_name_violation(validator, Contact("", "del Amo", None))
    assert has_first_name_violation(validator, Contact(None, "del Amo", None))  # <3>
