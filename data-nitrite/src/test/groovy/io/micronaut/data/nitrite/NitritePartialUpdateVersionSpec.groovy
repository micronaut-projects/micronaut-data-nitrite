package io.micronaut.data.nitrite

import io.micronaut.data.exceptions.OptimisticLockException
import io.micronaut.data.nitrite.model.IntegerVersionedBook
import io.micronaut.data.nitrite.model.TemporalVersionedBook
import io.micronaut.data.nitrite.model.TimestampedRecord
import io.micronaut.data.nitrite.repository.IntegerVersionedBookRepository
import io.micronaut.data.nitrite.repository.TemporalVersionedBookRepository
import io.micronaut.data.nitrite.repository.TimestampedRecordRepository
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import spock.lang.Specification

import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Partial updates whose {@code @Version} parameter restricts the update.
 */
@MicronautTest(transactional = false)
class NitritePartialUpdateVersionSpec extends Specification {

    @Inject
    TemporalVersionedBookRepository temporalRepository

    @Inject
    IntegerVersionedBookRepository integerRepository

    @Inject
    TimestampedRecordRepository timestampedRepository

    def cleanup() {
        temporalRepository.deleteAll()
        integerRepository.deleteAll()
        timestampedRepository.deleteAll()
    }

    void "a partial update replaces a temporal version"() {
        given:
        def book = temporalRepository.save(new TemporalVersionedBook("v1"))
        def initial = temporalRepository.findById(book.id).get().version
        sleep(20)
        def beforeUpdate = Instant.now().truncatedTo(ChronoUnit.MILLIS)

        when:
        def updated = temporalRepository.updateTitle(book.id, initial, "v2")
        def found = temporalRepository.findById(book.id).get()

        then:
        updated == 1
        found.title == "v2"
        found.version != null
        !found.version.isBefore(beforeUpdate)

        when: "the new version is good for a further update"
        temporalRepository.updateTitle(book.id, found.version, "v3")

        then:
        temporalRepository.findById(book.id).get().title == "v3"
    }

    void "a partial update with a stale temporal version is rejected"() {
        given:
        def book = temporalRepository.save(new TemporalVersionedBook("v1"))

        when:
        temporalRepository.updateTitle(book.id, Instant.EPOCH, "stale")

        then:
        thrown(OptimisticLockException)
        temporalRepository.findById(book.id).get().title == "v1"
    }

    void "a partial update increments the version whatever its parameter is called"() {
        given:
        def book = integerRepository.save(new IntegerVersionedBook("v1", 10))

        when:
        integerRepository.updateTitle(book.id, 0, "v2")
        def found = integerRepository.findById(book.id).get()

        then:
        found.title == "v2"
        found.version == 1

        when:
        integerRepository.updateByIdAndVersion(book.id, 1, "v3")
        found = integerRepository.findById(book.id).get()

        then:
        found.title == "v3"
        found.version == 2

        when:
        integerRepository.updateTitle(book.id, 0, "stale")

        then:
        thrown(OptimisticLockException)
        integerRepository.findById(book.id).get().title == "v3"
    }

    void "a partial update sets the updated timestamp"() {
        given:
        def record = timestampedRepository.save(new TimestampedRecord("v1"))
        def created = timestampedRepository.findById(record.id).get()
        sleep(20)

        when:
        timestampedRepository.updateName(record.id, 0L, "v2")
        def found = timestampedRepository.findById(record.id).get()

        then:
        found.name == "v2"
        found.version == 1
        found.dateCreated == created.dateCreated
        found.dateUpdated.isAfter(created.dateUpdated)

        when: "the update is not restricted by version"
        def previous = found.dateUpdated
        sleep(20)
        timestampedRepository.updateName(record.id, "v3")
        found = timestampedRepository.findById(record.id).get()

        then:
        found.name == "v3"
        found.version == 1
        found.dateUpdated.isAfter(previous)
    }
}
