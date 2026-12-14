from java.io import FileInputStream
from java.util import Properties


def property_keys(path: str) -> set[str]:
    properties = Properties()
    input_stream = FileInputStream(path)
    try:
        properties.load(input_stream)  # <1>
    finally:
        input_stream.close()
    return {str(key) for key in properties.stringPropertyNames()}


def test_keys_are_localized_in_every_language():
    default_keys = property_keys("config/i18n/messages_en.properties")
    suffixes = ["es"]  # <2>
    for suffix in suffixes:
        localized_keys = property_keys(f"config/i18n/messages_{suffix}.properties")
        assert default_keys == localized_keys  # <3>
