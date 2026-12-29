package example;

import io.micronaut.context.annotation.Replaces;
import io.micronaut.context.annotation.Requires;
import io.micronaut.data.exceptions.OptimisticLockException;
import io.micronaut.data.runtime.date.DateTimeProvider;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

@MicronautTest(transactional = false)
class VersionedBookTemporalRepositoryTest {

    @Inject
    VersionedBookTemporalRepository versionedBookTemporalRepository;

    @AfterEach
    void cleanup() {
        versionedBookTemporalRepository.deleteAll();
    }

    @Test
    void testVersionInitialization() {
        // Create a new versioned book with temporal version
        VersionedBookTemporal book = new VersionedBookTemporal("Initial Title");
        versionedBookTemporalRepository.save(book);

        assertNotNull(book.getId());
        assertNotNull(book.getVersion());

        // Verify version is stored
        VersionedBookTemporal found = versionedBookTemporalRepository.findById(book.getId()).orElse(null);
        assertNotNull(found);
        assertNotNull(found.getVersion());
    }

    @Test
    void testPartialUpdateWithTemporalVersion() {
        VersionedBookTemporal book = versionedBookTemporalRepository.save(new VersionedBookTemporal("Initial Title"));
        Instant version = versionedBookTemporalRepository.findById(book.getId()).orElseThrow().getVersion();

        versionedBookTemporalRepository.updateTitle(book.getId(), "New Title", version);

        VersionedBookTemporal updated = versionedBookTemporalRepository.findById(book.getId()).orElseThrow();
        assertEquals("New Title", updated.getTitle());
        // A second caller that still holds the original version is rejected
        assertThrows(OptimisticLockException.class,
            () -> versionedBookTemporalRepository.updateTitle(book.getId(), "Stale Title", version));
        assertEquals(version.plusNanos(1), updated.getVersion());
        assertEquals("New Title", versionedBookTemporalRepository.findById(book.getId()).orElseThrow().getTitle());
    }

    @Test
    void testPartialDeleteWithTemporalVersion() {
        VersionedBookTemporal book = new VersionedBookTemporal("To Delete");
        versionedBookTemporalRepository.save(book);

        assertNotNull(book.getId());
        assertNotNull(book.getVersion());

        // Delete with correct version should succeed
        versionedBookTemporalRepository.delete(book.getId(), book.getVersion());

        // Verify deletion
        VersionedBookTemporal deleted = versionedBookTemporalRepository.findById(book.getId()).orElse(null);
        assertNull(deleted);
    }

    @Singleton
    @Replaces(DateTimeProvider.class)
    @Requires(beans = VersionedBookTemporalRepositoryTest.class)
    static class FixedDateTimeProvider implements DateTimeProvider<OffsetDateTime> {
        @Override
        public OffsetDateTime getNow() {
            return OffsetDateTime.parse("2026-01-01T00:00:00Z");
        }
    }
}
