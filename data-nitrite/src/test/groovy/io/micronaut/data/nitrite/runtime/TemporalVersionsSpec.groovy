package io.micronaut.data.nitrite.runtime

import spock.lang.Specification

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZonedDateTime

class TemporalVersionsSpec extends Specification {

    void "a #previous.class.simpleName version moves from #previous to #expected when the clock says #clock"() {
        expect:
        TemporalVersions.next(previous, clock) == expected

        where:
        previous                                        | clock                                       || expected
        Instant.parse("2026-01-02T00:00:00Z")           | Instant.parse("2026-01-02T00:00:00Z")       || Instant.parse("2026-01-02T00:00:00.000000001Z")
        Instant.parse("2026-01-02T00:00:00Z")           | Instant.parse("2026-01-01T00:00:00Z")       || Instant.parse("2026-01-02T00:00:00.000000001Z")
        Instant.parse("2026-01-02T00:00:00Z")           | Instant.parse("2026-01-03T00:00:00Z")       || Instant.parse("2026-01-03T00:00:00Z")
        LocalDateTime.parse("2026-01-02T00:00")         | LocalDateTime.parse("2026-01-02T00:00")     || LocalDateTime.parse("2026-01-02T00:00:00.000000001")
        LocalDateTime.parse("2026-01-02T00:00")         | LocalDateTime.parse("2026-01-01T00:00")     || LocalDateTime.parse("2026-01-02T00:00:00.000000001")
        LocalDateTime.parse("2026-01-02T00:00")         | LocalDateTime.parse("2026-01-03T00:00")     || LocalDateTime.parse("2026-01-03T00:00")
        LocalDate.parse("2026-01-02")                   | LocalDate.parse("2026-01-02")               || LocalDate.parse("2026-01-03")
        LocalDate.parse("2026-01-02")                   | LocalDate.parse("2026-01-01")               || LocalDate.parse("2026-01-03")
        LocalDate.parse("2026-01-02")                   | LocalDate.parse("2026-01-05")               || LocalDate.parse("2026-01-05")
        LocalTime.parse("10:00")                        | LocalTime.parse("10:00")                    || LocalTime.parse("10:00:00.000000001")
        LocalTime.parse("10:00")                        | LocalTime.parse("09:00")                    || LocalTime.parse("10:00:00.000000001")
        LocalTime.parse("10:00")                        | LocalTime.parse("11:00")                    || LocalTime.parse("11:00")
        LocalTime.MAX                                   | LocalTime.parse("10:00")                    || LocalTime.MIDNIGHT
        OffsetDateTime.parse("2026-01-02T00:00Z")       | OffsetDateTime.parse("2026-01-02T00:00Z")   || OffsetDateTime.parse("2026-01-02T00:00:00.000000001Z")
        // The same instant at another offset is stored as different text, but is no later
        OffsetDateTime.parse("2026-01-02T00:00Z")       | OffsetDateTime.parse("2026-01-02T01:00+01:00") || OffsetDateTime.parse("2026-01-02T00:00:00.000000001Z")
        OffsetDateTime.parse("2026-01-02T00:00Z")       | OffsetDateTime.parse("2026-01-02T00:30+01:00") || OffsetDateTime.parse("2026-01-02T00:00:00.000000001Z")
        OffsetDateTime.parse("2026-01-02T00:00Z")       | OffsetDateTime.parse("2026-01-03T00:00Z")   || OffsetDateTime.parse("2026-01-03T00:00Z")
        ZonedDateTime.parse("2026-01-02T00:00Z")        | ZonedDateTime.parse("2026-01-01T00:00Z")    || ZonedDateTime.parse("2026-01-02T00:00:00.000000001Z")
        ZonedDateTime.parse("2026-01-02T00:00Z")        | ZonedDateTime.parse("2026-01-03T00:00Z")    || ZonedDateTime.parse("2026-01-03T00:00Z")
    }

    void "a version that is not temporal is left as generated"() {
        expect:
        TemporalVersions.next(previous, 2L) == 2L

        where:
        previous << [1L, 2L, null]
    }
}
