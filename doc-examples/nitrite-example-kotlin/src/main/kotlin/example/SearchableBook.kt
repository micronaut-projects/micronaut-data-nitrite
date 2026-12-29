package example

import io.micronaut.data.annotation.Id
import io.micronaut.data.annotation.MappedEntity
import io.micronaut.data.annotation.search.SearchField
import io.micronaut.data.annotation.search.SearchWeight
import io.micronaut.data.annotation.search.Searchable

// tag::searchable-book[]
@MappedEntity
@Searchable
data class SearchableBook(
    @field:Id val id: Long,
    @field:SearchField(weight = SearchWeight.HIGH) val title: String,
    @field:SearchField(weight = SearchWeight.LOW) val description: String
)
// end::searchable-book[]
