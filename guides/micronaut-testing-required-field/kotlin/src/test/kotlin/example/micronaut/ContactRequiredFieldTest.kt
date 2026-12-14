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
package example.micronaut

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import jakarta.validation.Validator
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@MicronautTest(startApplication = false) // <1>
class ContactRequiredFieldTest {

    @Inject
    lateinit var validator: Validator // <2>

    @Test
    fun firstNameCannotBeBlank() {
        assertTrue(hasFirstNameViolation(Contact("", "del Amo", null)))
        assertTrue(hasFirstNameViolation(Contact(null, "del Amo", null)))
    }

    private fun hasFirstNameViolation(contact: Contact): Boolean =
        validator.validate(contact)
            .any { it.propertyPath.toString() == "firstName" } // <3>
}
