from example.micronaut.basic_calculator import BasicCalculator
from example.micronaut.calculator import Calculator


def test_primary_calculator_is_selected(my_context):
    calculator = my_context.getBean(Calculator)
    assert calculator == my_context.getBean(BasicCalculator)  # <1>
    assert len(my_context.getBeansOfType(Calculator)) == 2  # <2>
