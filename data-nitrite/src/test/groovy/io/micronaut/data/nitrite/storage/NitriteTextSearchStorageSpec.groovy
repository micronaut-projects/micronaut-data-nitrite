package io.micronaut.data.nitrite.storage

import io.micronaut.context.ApplicationContext
import io.micronaut.data.model.Pageable
import io.micronaut.data.nitrite.repository.NitriteBookSearchRepository
import io.micronaut.data.nitrite.spi.NitriteProviders
import io.micronaut.data.nitrite.spi.NitriteSpatialSupport
import io.micronaut.data.search.tck.entities.Book
import org.dizitart.no2.Nitrite
import spock.lang.Specification
import spock.lang.TempDir

class NitriteTextSearchStorageSpec extends Specification {

    @TempDir
    File directory

    protected List<String> storageModes() {
        ["IN_MEMORY", "MVSTORE"]
    }

    protected boolean spatialPresent() {
        false
    }

    void "text search matches, ranks and tracks writes on #mode with spatial integration #spatial"() {
        given:
        File path = new File(directory, "search.db")
        Map<String, Object> properties = ["micronaut.nitrite.default.storage-mode": mode]
        if (mode != "IN_MEMORY") {
            properties["micronaut.nitrite.default.db-path"] = path.absolutePath
        }
        def context = ApplicationContext.run(properties)
        def repository = context.getBean(NitriteBookSearchRepository)
        def nitrite = context.getBean(Nitrite)
        assert !NitriteProviders.load(NitriteSpatialSupport).isEmpty() == spatial

        when:
        def titleMatch = repository.save(new Book("Rust Programming", "A systems guide", "Taylor", 350))
        def descriptionMatch = repository.save(new Book("Systems Handbook", "An introduction to Rust programming", "Chen", 400))
        repository.save(new Book("Travel Handbook", "A coast to coast guide", "Taylor", 200))
        def first = repository.search("programming", Pageable.from(0, 1))
        def second = repository.search("programming", Pageable.from(1, 1))

        then:
        nitrite.getCollection("search_book").hasIndex("title")
        nitrite.getCollection("search_book").hasIndex("description")
        path.exists() == (mode != "IN_MEMORY")
        repository.findByTitleSearchPrefix("prog")*.id == [titleMatch.id]
        repository.searchByDescriptionSearchPhrase("Rust programming").results()*.entity()*.id == [descriptionMatch.id]
        first.results()*.entity()*.id == [titleMatch.id]
        second.results()*.entity()*.id == [descriptionMatch.id]
        first.results().first().score().value() > second.results().first().score().value()
        first.totalHits() == 2
        second.totalHits() == 2

        when:
        titleMatch.title = "Rust Internals"
        repository.update(titleMatch)

        then:
        repository.findByTitleSearchPrefix("prog").isEmpty()
        repository.searchByNativeTitle("programming").results().isEmpty()
        repository.searchByNativeTitle("internals").results()*.entity()*.id == [titleMatch.id]
        repository.search("programming").results()*.entity()*.id == [descriptionMatch.id]

        when:
        repository.deleteById(descriptionMatch.id)

        then:
        repository.searchByDescriptionSearchPhrase("Rust programming").totalHits() == 0
        repository.search("programming").totalHits() == 0

        cleanup:
        context?.close()

        where:
        mode << storageModes()
        spatial = spatialPresent()
    }
}
