package example;

import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.MappedEntity;
import io.micronaut.data.annotation.search.SearchField;
import io.micronaut.data.annotation.search.SearchWeight;
import io.micronaut.data.annotation.search.Searchable;

// tag::searchable-book[]
@MappedEntity
@Searchable
public record SearchableBook(
    @Id long id,
    @SearchField(weight = SearchWeight.HIGH) String title,
    @SearchField(weight = SearchWeight.LOW) String description
) {
}
// end::searchable-book[]
