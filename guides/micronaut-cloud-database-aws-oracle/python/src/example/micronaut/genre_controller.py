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
from jakarta.inject import Inject
from jakarta.validation import Valid
from micronaut.http import HttpHeaders, HttpResponse, HttpStatus
from micronaut.http.annotation import Body, Delete, Get, Post, Put, Status
from micronaut.scheduling import TaskExecutors
from micronaut.scheduling.annotation import ExecuteOn

from .domain.genre import Genre
from .genre_repository import GenreRepository
from .genre_update_command import GenreUpdateCommand

Pageable = java.type("io.micronaut.data.model.Pageable")

genre_repository: Annotated[GenreRepository, Inject]


@ExecuteOn(TaskExecutors.BLOCKING)
@Get("/genres/{id}")
def show(id: int) -> Genre | None:
    return genre_repository.findById(id).orElse(None)


@ExecuteOn(TaskExecutors.BLOCKING)
@Put("/genres")
def update(command: Annotated[GenreUpdateCommand, Body, Valid]) -> HttpResponse:
    genre_repository.update(command.id, command.name)
    return HttpResponse.noContent().header(
        HttpHeaders.LOCATION, f"/genres/{command.id}"
    )


@ExecuteOn(TaskExecutors.BLOCKING)
@Get("/genres/list")
def list(pageable: Annotated[Pageable, Valid]) -> list[Genre]:
    return genre_repository.findAll(pageable)


@ExecuteOn(TaskExecutors.BLOCKING)
@Post("/genres")
def save(genre: Annotated[Genre, Body, Valid]) -> HttpResponse[Genre]:
    saved = genre_repository.save(genre)
    return HttpResponse.created(saved).header(
        HttpHeaders.LOCATION, f"/genres/{saved.id}"
    )


@ExecuteOn(TaskExecutors.BLOCKING)
@Delete("/genres/{id}")
@Status(HttpStatus.NO_CONTENT)
def delete(id: int) -> None:
    genre_repository.deleteById(id)
