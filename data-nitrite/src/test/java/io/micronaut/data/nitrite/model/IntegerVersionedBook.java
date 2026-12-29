package io.micronaut.data.nitrite.model;

import io.micronaut.data.annotation.GeneratedValue;
import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.MappedProperty;
import io.micronaut.data.annotation.Version;

@MappedEntity
public class IntegerVersionedBook {
    @Id @GeneratedValue String id;
    String title;
    int pages;
    @Version @MappedProperty("rev") Integer version;

    public IntegerVersionedBook(String title, int pages) {
        this.title = title;
        this.pages = pages;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getPages() { return pages; }
    public void setPages(int pages) { this.pages = pages; }
    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
