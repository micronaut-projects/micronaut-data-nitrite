package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertNotNull, assertTrue}
import org.junit.jupiter.api.{AfterEach, Test}

@MicronautTest(transactional = false)
class VersionedBookTemporalRepositoryTest(repository: VersionedBookTemporalRepository):

  @AfterEach
  def cleanup(): Unit =
    repository.deleteAll()

  @Test
  def testVersionInitialization(): Unit =
    val book = VersionedBookTemporal("Initial Title")
    repository.save(book)

    assertNotNull(book.id)
    assertNotNull(book.version)
    assertEquals(book.version, repository.findById(book.id).orElseThrow().version)

  @Test
  def testPartialDeleteWithVersion(): Unit =
    val book = repository.save(VersionedBookTemporal("To Delete"))
    repository.delete(book.id, book.version)

    assertTrue(repository.findById(book.id).isEmpty)
