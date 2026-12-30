package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertNotNull, assertTrue}
import org.junit.jupiter.api.{AfterEach, Test}

@MicronautTest(transactional = false)
class BookRepositoryTest(bookRepository: BookRepository):

  @AfterEach
  def cleanup(): Unit =
    bookRepository.deleteAll()

  @Test
  def testCrud(): Unit =
    // Create
    val book = Book("The Stand")
    bookRepository.save(book)
    assertNotNull(book.id)

    // Read
    assertEquals("The Stand", bookRepository.findById(book.id).orElseThrow().title)

    // Update
    bookRepository.update(book.id, "Changed")
    assertEquals("Changed", bookRepository.findById(book.id).orElseThrow().title)

    // Delete
    bookRepository.deleteById(book.id)
    assertEquals(0, bookRepository.count())

  @Test
  def testFindByTitle(): Unit =
    bookRepository.save(Book("The Stand"))

    assertTrue(bookRepository.findByTitle("The Stand").isPresent)
