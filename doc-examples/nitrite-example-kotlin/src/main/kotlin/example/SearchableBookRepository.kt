package example

import io.micronaut.data.model.search.SearchResults
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository
import io.micronaut.data.repository.SearchRepository

// tag::search-repository[]
@NitriteRepository
interface SearchableBookRepository : CrudRepository<SearchableBook, Long>, SearchRepository<SearchableBook, Long> {
    fun searchByDescriptionSearchPhrase(phrase: String): SearchResults<SearchableBook>

    fun findByTitleSearchPrefix(prefix: String): List<SearchableBook>
}
// end::search-repository[]
