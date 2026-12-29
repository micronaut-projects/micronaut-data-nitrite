package example

import io.micronaut.data.model.search.SearchResults
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository
import io.micronaut.data.repository.SearchRepository

// tag::search-repository[]
@NitriteRepository
interface SearchableBookRepository
    extends CrudRepository<SearchableBook, Long>, SearchRepository<SearchableBook, Long> {

    SearchResults<SearchableBook> searchByDescriptionSearchPhrase(String phrase)

    List<SearchableBook> findByTitleSearchPrefix(String prefix)
}
// end::search-repository[]
