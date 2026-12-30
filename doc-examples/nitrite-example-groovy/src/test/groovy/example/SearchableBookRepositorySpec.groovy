package example

import io.micronaut.data.model.Pageable
import io.micronaut.data.model.search.SearchQuery
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import spock.lang.Specification

@MicronautTest(transactional = false)
class SearchableBookRepositorySpec extends Specification {

    @Inject SearchableBookRepository repository

    // tag::search-usage[]
    void "search books"() {
        given:
        repository.save(new SearchableBook(id: 1L, title: "Rust Programming", description: "A systems guide"))
        repository.save(new SearchableBook(id: 2L, title: "Systems Handbook", description: "An introduction to Rust programming"))

        when:
        def phrase = repository.searchByDescriptionSearchPhrase("Rust programming")
        def prefix = repository.findByTitleSearchPrefix("prog")
        def first = repository.search("programming", Pageable.from(0, 1))
        def second = repository.search("programming", Pageable.from(1, 1))
        def titleOnly = repository.search(SearchQuery.builder("rust").fields("title").build())

        then:
        phrase.results()*.entity()*.title == ["Systems Handbook"]
        prefix*.title == ["Rust Programming"]
        first.totalHits() == 2
        first.results()*.entity()*.title == ["Rust Programming"]
        second.results()*.entity()*.title == ["Systems Handbook"]
        first.results().first().score().value() > second.results().first().score().value()
        titleOnly.totalHits() == 1
        titleOnly.results()*.entity()*.title == ["Rust Programming"]
    }
    // end::search-usage[]
}
