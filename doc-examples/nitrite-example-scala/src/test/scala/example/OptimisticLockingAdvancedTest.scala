package example

import io.micronaut.data.exceptions.OptimisticLockException
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertThrows, assertTrue}
import org.junit.jupiter.api.{AfterEach, Test}

@MicronautTest(transactional = false)
class OptimisticLockingAdvancedTest(repository: VersionedBookRepository, temporalRepository: VersionedBookTemporalRepository):

  @AfterEach
  def cleanup(): Unit =
    repository.deleteAll()
    temporalRepository.deleteAll()

  @Test
  def testUpdateIncrementsTheVersion(): Unit =
    val book = repository.save(VersionedBook("Initial"))
    book.title = "Changed"
    repository.update(book)

    val found = repository.findById(book.id).orElseThrow()
    assertEquals("Changed", found.title)
    assertEquals(1L, found.version)

  @Test
  def testStaleUpdateIsRejected(): Unit =
    val book = repository.save(VersionedBook("Initial"))
    val stale = repository.findById(book.id).orElseThrow()
    book.title = "Changed"
    repository.update(book)

    stale.title = "Stale"
    assertThrows(classOf[OptimisticLockException], () => repository.update(stale))

  @Test
  def testPartialUpdateWithVersion(): Unit =
    val book = repository.save(VersionedBook("Initial"))
    repository.updateTitle(book.id, "Changed", book.version)

    val updated = repository.findById(book.id).orElseThrow()
    assertEquals("Changed", updated.title)
    assertEquals(1L, updated.version)

    // The stored version is now 1, so 0 is stale
    assertThrows(classOf[OptimisticLockException], () => repository.updateTitle(book.id, "Stale", 0))
    assertEquals("Changed", repository.findById(book.id).orElseThrow().title)

  @Test
  def testPartialDeleteWithStaleVersionIsRejected(): Unit =
    val book = repository.save(VersionedBook("Initial"))

    assertThrows(classOf[OptimisticLockException], () => repository.delete(book.id, 42))
    assertEquals(1, repository.count())

  @Test
  def testPartialUpdateWithTemporalVersion(): Unit =
    val book = temporalRepository.save(VersionedBookTemporal("Initial"))
    val version = temporalRepository.findById(book.id).orElseThrow().version
    temporalRepository.updateTitle(book.id, "Changed", version)

    // A partial update moves a temporal version forward by one nanosecond
    val updated = temporalRepository.findById(book.id).orElseThrow()
    assertEquals("Changed", updated.title)
    assertEquals(version.plusNanos(1), updated.version)

    // A second caller that still holds the original version is rejected
    assertThrows(classOf[OptimisticLockException], () => temporalRepository.updateTitle(book.id, "Stale", version))
    assertEquals("Changed", temporalRepository.findById(book.id).orElseThrow().title)

  @Test
  def testPartialDeleteWithTemporalVersion(): Unit =
    val book = temporalRepository.save(VersionedBookTemporal("To Delete"))
    temporalRepository.delete(book.id, book.version)

    assertTrue(temporalRepository.findById(book.id).isEmpty)
