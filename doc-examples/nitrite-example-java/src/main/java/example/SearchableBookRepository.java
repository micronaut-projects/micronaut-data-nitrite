package example;

import io.micronaut.data.model.search.SearchResults;
import io.micronaut.data.nitrite.annotation.NitriteRepository;
import io.micronaut.data.repository.CrudRepository;
import io.micronaut.data.repository.SearchRepository;

import java.util.List;

// tag::search-repository[]
@NitriteRepository
public interface SearchableBookRepository
    extends CrudRepository<SearchableBook, Long>, SearchRepository<SearchableBook, Long> {

    SearchResults<SearchableBook> searchByDescriptionSearchPhrase(String phrase);

    List<SearchableBook> findByTitleSearchPrefix(String prefix);
}
// end::search-repository[]
