/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package example.micronaut;

import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(startApplication = false) // <1>
class ContactRequiredFieldTest {

    @Inject
    Validator validator; // <2>

    @Test
    void firstNameCannotBeBlank() {
        assertTrue(hasFirstNameViolation(new Contact("", "del Amo", null)));
        assertTrue(hasFirstNameViolation(new Contact(null, "del Amo", null)));
    }

    private boolean hasFirstNameViolation(Contact contact) {
        return validator.validate(contact).stream()
                .anyMatch(violation -> "firstName".equals(violation.getPropertyPath().toString())); // <3>
    }
}
