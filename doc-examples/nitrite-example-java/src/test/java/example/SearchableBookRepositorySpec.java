package example;

import io.micronaut.data.model.Pageable;
import io.micronaut.data.model.search.SearchQuery;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@MicronautTest(transactional = false)
class SearchableBookRepositorySpec {

    @Inject
    SearchableBookRepository repository;

    // tag::search-usage[]
    @Test
    void searchBooks() {
        repository.save(new SearchableBook(1L, "Rust Programming", "A systems guide"));
        repository.save(new SearchableBook(2L, "Systems Handbook", "An introduction to Rust programming"));

        var phrase = repository.searchByDescriptionSearchPhrase("Rust programming");
        assertEquals("Systems Handbook", phrase.results().getFirst().entity().title());

        var prefix = repository.findByTitleSearchPrefix("prog");
        assertEquals("Rust Programming", prefix.getFirst().title());

        var first = repository.search("programming", Pageable.from(0, 1));
        var second = repository.search("programming", Pageable.from(1, 1));
        assertEquals(2, first.totalHits());
        assertEquals("Rust Programming", first.results().getFirst().entity().title());
        assertEquals("Systems Handbook", second.results().getFirst().entity().title());
        assertTrue(first.results().getFirst().score().value() > second.results().getFirst().score().value());

        var titleOnly = repository.search(SearchQuery.builder("rust").fields("title").build());
        assertEquals(1, titleOnly.totalHits());
        assertEquals("Rust Programming", titleOnly.results().getFirst().entity().title());
    }
    // end::search-usage[]
}
