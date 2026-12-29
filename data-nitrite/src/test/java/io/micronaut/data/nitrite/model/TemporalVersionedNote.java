package io.micronaut.data.nitrite.model;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.Version;

import java.time.OffsetDateTime;

/** An immutable entity whose version is stored as text. */
@MappedEntity
public record TemporalVersionedNote(
    @Id String id,
    String title,
    @Version @Nullable OffsetDateTime version) {

    public TemporalVersionedNote withTitle(String changed) {
        return new TemporalVersionedNote(id, changed, version);
    }
}
