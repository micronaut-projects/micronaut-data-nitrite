package io.micronaut.data.nitrite.repository;

import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.Version;
import io.micronaut.data.nitrite.annotation.NitriteRepository;
import io.micronaut.data.nitrite.model.TemporalVersionedNote;
import io.micronaut.data.repository.CrudRepository;

import java.time.OffsetDateTime;

@NitriteRepository
public interface TemporalVersionedNoteRepository extends CrudRepository<TemporalVersionedNote, String> {

    long updateTitle(@Id String id, @Version OffsetDateTime version, String title);
}
