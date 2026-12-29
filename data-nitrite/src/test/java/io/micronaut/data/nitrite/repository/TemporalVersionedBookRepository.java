package io.micronaut.data.nitrite.repository;

import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.Version;
import io.micronaut.data.nitrite.annotation.NitriteRepository;
import io.micronaut.data.nitrite.model.TemporalVersionedBook;
import io.micronaut.data.repository.CrudRepository;

import java.time.Instant;

@NitriteRepository
public interface TemporalVersionedBookRepository extends CrudRepository<TemporalVersionedBook, String> {

    long updateTitle(@Id String id, @Version Instant version, String title);
}
