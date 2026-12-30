package example

import io.micronaut.data.model.Pageable
import io.micronaut.data.model.search.SearchQuery
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@MicronautTest(transactional = false)
class SearchableBookRepositorySpec {

    @Inject
    lateinit var repository: SearchableBookRepository

    // tag::search-usage[]
    @Test
    fun searchBooks() {
        repository.save(SearchableBook(1L, "Rust Programming", "A systems guide"))
        repository.save(SearchableBook(2L, "Systems Handbook", "An introduction to Rust programming"))

        val phrase = repository.searchByDescriptionSearchPhrase("Rust programming")
        assertEquals("Systems Handbook", phrase.results().single().entity().title)

        val prefix = repository.findByTitleSearchPrefix("prog")
        assertEquals("Rust Programming", prefix.single().title)

        val first = repository.search("programming", Pageable.from(0, 1))
        val second = repository.search("programming", Pageable.from(1, 1))
        assertEquals(2L, first.totalHits())
        assertEquals("Rust Programming", first.results().single().entity().title)
        assertEquals("Systems Handbook", second.results().single().entity().title)
        assertTrue(first.results().single().score().value() > second.results().single().score().value())

        val titleOnly = repository.search(SearchQuery.builder("rust").fields("title").build())
        assertEquals(1L, titleOnly.totalHits())
        assertEquals("Rust Programming", titleOnly.results().single().entity().title)
    }
    // end::search-usage[]
}
