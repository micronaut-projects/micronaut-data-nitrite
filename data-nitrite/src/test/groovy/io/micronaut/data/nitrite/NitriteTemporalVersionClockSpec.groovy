package io.micronaut.data.nitrite

import io.micronaut.data.exceptions.OptimisticLockException
import io.micronaut.data.nitrite.model.TemporalVersionedBook
import io.micronaut.data.nitrite.model.TemporalVersionedNote
import io.micronaut.data.nitrite.repository.TemporalVersionedBookRepository
import io.micronaut.data.nitrite.repository.TemporalVersionedNoteRepository
import io.micronaut.data.tck.tests.MockedDateTimeProvider
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import spock.lang.Specification

import java.time.OffsetDateTime

/**
 * Every update moves a temporal version forward, so that a caller holding the previous one is
 * rejected, whatever the clock does between the two.
 */
@MicronautTest(transactional = false)
class NitriteTemporalVersionClockSpec extends Specification {

    static final OffsetDateTime START = OffsetDateTime.parse("2026-01-01T12:00:00Z")

    @Inject
    TemporalVersionedBookRepository books

    @Inject
    TemporalVersionedNoteRepository notes

    @Inject
    MockedDateTimeProvider clock

    def setup() {
        clock.value = START
    }

    def cleanup() {
        clock.value = null
        books.deleteAll()
        notes.deleteAll()
    }

    void "#operation of a mutable entity rejects the previous version when the clock moves by #seconds s"() {
        given:
        def id = books.save(new TemporalVersionedBook("v1")).id
        def first = books.findById(id).get()
        def stale = books.findById(id).get()
        clock.value = START.plusSeconds(seconds)

        when:
        first.title = "v2"
        update(books, first)

        then:
        def stored = books.findById(id).get()
        stored.title == "v2"
        stored.version == (seconds > 0 ? START.plusSeconds(seconds).toInstant() : START.toInstant().plusNanos(1))
        operation.startsWith("partial") || first.version == stored.version

        when:
        stale.title = "stale"
        update(books, stale)

        then:
        thrown(OptimisticLockException)
        books.findById(id).get().title == "v2"

        when: "the version that was stored is good for a further update"
        stored.title = "v3"
        update(books, stored)

        then:
        books.findById(id).get().title == "v3"

        where:
        [operation, update, seconds] << cases()
    }

    void "#operation of an immutable entity rejects the previous version when the clock moves by #seconds s"() {
        given:
        def id = notes.save(new TemporalVersionedNote("note", "v1", null)).id()
        def stale = notes.findById(id).get()
        clock.value = START.plusSeconds(seconds)

        when:
        update(notes, stale.withTitle("v2"))

        then:
        def stored = notes.findById(id).get()
        stored.title() == "v2"
        stored.version().toInstant() == (seconds > 0 ? START.plusSeconds(seconds) : START.plusNanos(1)).toInstant()

        when:
        update(notes, stale.withTitle("stale"))

        then:
        thrown(OptimisticLockException)
        notes.findById(id).get().title() == "v2"

        where:
        [operation, update, seconds] << cases()
    }

    private static List<List<Object>> cases() {
        [
            ["partial update", { repository, entity -> repository.updateTitle(entity.id, entity.version, entity.title) }],
            ["update", { repository, entity -> repository.update(entity) }],
            ["save", { repository, entity -> repository.save(entity) }],
            ["updateAll", { repository, entity -> repository.updateAll([entity]) }],
            ["saveAll", { repository, entity -> repository.saveAll([entity]) }],
        ].collectMany { path -> [0, -60, 60].collect { seconds -> [*path, seconds] } }
    }
}
