package io.micronaut.data.nitrite

import io.micronaut.data.exceptions.NonUniqueResultException
import io.micronaut.data.model.Pageable
import io.micronaut.data.model.Sort
import io.micronaut.data.nitrite.model.CriteriaPerson
import io.micronaut.data.nitrite.model.TimestampedRecord
import io.micronaut.data.nitrite.repository.ProjectionPersonRepository
import io.micronaut.data.nitrite.repository.TimestampedRecordRepository
import io.micronaut.data.nitrite.runtime.DefaultNitriteRepositoryOperations
import io.micronaut.data.nitrite.runtime.mapping.NitriteEntityMapper
import io.micronaut.data.nitrite.runtime.query.GeneratedQueryParser
import io.micronaut.data.nitrite.runtime.read.CollectionProjectionMapper
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import org.dizitart.no2.collection.Document
import spock.lang.Specification

/**
 * Distinct projections return each combination of the projected values once.
 */
@MicronautTest(transactional = false)
class NitriteDistinctProjectionSpec extends Specification {

    @Inject
    ProjectionPersonRepository repository

    @Inject
    TimestampedRecordRepository timestampedRepository

    @Inject
    DefaultNitriteRepositoryOperations operations

    def setup() {
        repository.saveAll([
            new CriteriaPerson("Bob", 40),
            new CriteriaPerson("Ada", 30),
            new CriteriaPerson("Ada", 30),
            new CriteriaPerson("Ada", 50),
            new CriteriaPerson("Cleo", 20),
            new CriteriaPerson("Bob", 60)
        ])
    }

    def cleanup() {
        timestampedRepository.deleteAll()
        repository.deleteAll()
    }

    void "a derived distinct projection returns each value once"() {
        expect:
        repository.findDistinctName().toSorted() == ["Ada", "Bob", "Cleo"]
        repository.findDistinctNameByAgeGreaterThan(35).toSorted() == ["Ada", "Bob"]
        repository.findDistinctNameOrderByNameDesc() == ["Cleo", "Bob", "Ada"]
        repository.countDistinctName() == 3
    }

    void "a projection without distinct keeps the duplicates"() {
        expect:
        repository.findNameByAgeGreaterThan(35).toSorted() == ["Ada", "Bob", "Bob"]
    }

    void "a page counts distinct values rather than documents"() {
        given:
        def sort = Sort.of(Sort.Order.asc("name"))

        expect:
        repository.findDistinctName(Pageable.from(0, 2, sort)) == ["Ada", "Bob"]
        repository.findDistinctName(Pageable.from(1, 2, sort)) == ["Cleo"]

        when:
        def page = repository.listDistinctName(Pageable.from(0, 2, sort))

        then:
        page.content == ["Ada", "Bob"]
        page.totalSize == 3
        page.totalPages == 2
    }

    void "a missing value is neither returned nor counted"() {
        given:
        repository.saveAll([new CriteriaPerson(null, 10), new CriteriaPerson(null, 11)])
        def cb = operations.criteriaBuilder
        def query = cb.createQuery(String)
        def root = query.from(CriteriaPerson)
        query.select(root.get("name")).distinct(true).orderBy(cb.asc(root.get("name")))

        when:
        def page = repository.listDistinctName(Pageable.from(0, 2, Sort.of(Sort.Order.asc("name"))))

        then:
        page.content == ["Ada", "Bob"]
        page.totalSize == 3
        operations.findAll(query, 0, 2) == ["Ada", "Bob"]
    }

    void "a distinct tuple keeps a missing value"() {
        given:
        repository.saveAll([new CriteriaPerson(null, 10), new CriteriaPerson(null, 10)])
        def cb = operations.criteriaBuilder
        def query = cb.createTupleQuery()
        def root = query.from(CriteriaPerson)
        query.multiselect(root.get("name"), root.get("age")).distinct(true).where(cb.lessThan(root.get("age"), 15))

        expect:
        operations.findAll(query).collect { [it.get(0), it.get(1)] } == [[null, 10]]
    }

    void "a distinct read stops at the end of its window"() {
        given:
        def read = 0
        def documents = ["Ada", "Ada", "Bob", "Cleo", "Dan"].collect { Document.createDocument("name", it) }
        def source = { -> documents.stream().peek { read++ }.iterator() } as Iterable<Document>
        def mapper = new CollectionProjectionMapper(null, new NitriteEntityMapper(null, null, null))

        expect:
        CollectionProjectionMapper.window(mapper.distinct(source, ["name"], null, String, false), 0, 2)*.get("name") == ["Ada", "Bob"]
        read == 3
    }

    void "words inside a JSON query do not make it distinct"() {
        expect:
        !GeneratedQueryParser.isDistinctProjection('{"description":"SELECT DISTINCT example","$project":{"name":1}}')
        GeneratedQueryParser.isDistinctProjection("SELECT DISTINCT person_.name FROM person person_")
        !GeneratedQueryParser.isDistinctProjection("SELECT person_.name FROM person person_")
    }

    void "a single distinct result accepts documents that share the value"() {
        expect:
        repository.findDistinctNameByNameLike("Ad%").get() == "Ada"
    }

    void "a distinct criteria query returns each value once"() {
        given:
        def cb = operations.criteriaBuilder
        def query = cb.createQuery(String)
        def root = query.from(CriteriaPerson)
        query.select(root.get("name")).distinct(true).orderBy(cb.asc(root.get("name")))

        expect:
        operations.findAll(query) == ["Ada", "Bob", "Cleo"]
        operations.findAll(query, 1, 1) == ["Bob"]

        when:
        query.limit(0)

        then:
        operations.findAll(query).isEmpty()
    }

    void "a single Long projection returns the value and not a count"() {
        given:
        timestampedRepository.saveAll([new TimestampedRecord("a"), new TimestampedRecord("b")])
        def cb = operations.criteriaBuilder
        def query = cb.createQuery(Long)
        query.select(query.from(TimestampedRecord).get("version")).distinct(distinct)
        def count = cb.createQuery(Long)
        count.select(cb.count(count.from(TimestampedRecord)))

        expect:
        operations.findOne(query) == 0L
        operations.findOne(count) == 2L

        where:
        distinct << [true, false]
    }

    void "a single distinct result is rejected when there are several values"() {
        when:
        repository.findDistinctNameByNameLike("%")

        then:
        thrown(NonUniqueResultException)
    }

    void "distinct applies to the combination of the selected values"() {
        given:
        def cb = operations.criteriaBuilder
        def query = cb.createTupleQuery()
        def root = query.from(CriteriaPerson)
        query.multiselect(root.get("name"), root.get("age")).distinct(true)
            .orderBy(cb.asc(root.get("name")), cb.asc(root.get("age")))

        expect:
        operations.findAll(query).collect { [it.get(0), it.get(1)] } ==
            [["Ada", 30], ["Ada", 50], ["Bob", 40], ["Bob", 60], ["Cleo", 20]]
    }
}
