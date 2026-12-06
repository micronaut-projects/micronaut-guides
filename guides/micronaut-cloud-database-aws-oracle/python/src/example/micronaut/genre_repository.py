# Copyright 2026 original authors
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
# https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

from typing import Annotated

import java
from jakarta.validation.constraints import NotBlank
from micronaut.data.annotation import Query
from micronaut.data.jdbc.annotation import JdbcRepository
from micronaut.data.model.query.builder.sql import Dialect
from micronaut.data.repository import GenericRepository

from .domain.genre import Genre

Pageable = java.type("io.micronaut.data.model.Pageable")
Optional = java.type("java.util.Optional")


@JdbcRepository(dialect=Dialect.ORACLE)  # <1>
class GenreRepository(GenericRepository[Genre, int]):  # <2>

    @Query("SELECT id, name FROM genre WHERE id = :id")
    def findById(self, id: int) -> Optional[Genre]: ...

    @Query("SELECT id, name FROM genre")
    def findAll(self, pageable: Pageable) -> list[Genre]: ...

    @Query("INSERT INTO genre (name) VALUES (:name)")
    def insertGenre(self, name: Annotated[str, NotBlank]) -> int: ...

    @Query("SELECT id, name FROM genre WHERE name = :name")
    def findGenreByName(self, name: str) -> Optional[Genre]: ...

    @Query("UPDATE genre SET name = :name WHERE id = :id")
    def update(self, id: int, name: Annotated[str, NotBlank]) -> int: ...

    @Query("DELETE FROM genre WHERE id = :id")
    def deleteById(self, id: int) -> int: ...
