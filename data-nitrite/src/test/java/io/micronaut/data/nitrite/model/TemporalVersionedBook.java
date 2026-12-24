package io.micronaut.data.nitrite.model;

import io.micronaut.data.annotation.GeneratedValue;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.Version;

import java.time.Instant;

@MappedEntity
public class TemporalVersionedBook {
    @Id @GeneratedValue String id;
    String title;
    @Version Instant version;

    public TemporalVersionedBook(String title) {
        this.title = title;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Instant getVersion() { return version; }
    public void setVersion(Instant version) { this.version = version; }
}
