package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{AfterEach, Test}

import scala.jdk.CollectionConverters.*

@MicronautTest(transactional = false)
class BookRepositoryAdvancedTest(bookRepository: BookRepository, authorRepository: AuthorRepository):

  @AfterEach
  def cleanup(): Unit =
    bookRepository.deleteAll()
    authorRepository.deleteAll()

  @Test
  def testCaseInsensitiveQuery(): Unit =
    save("The Stand", "the shinning", "THE IT")

    assertEquals(List("The Stand"), bookRepository.findByTitleIgnoreCase("the stand").map(_.title))
    assertEquals(3, bookRepository.findByTitleContainsIgnoreCase("the").size)

  @Test
  def testInQueryWithList(): Unit =
    save("Book A", "Book B", "Book C", "Book D")

    val results = bookRepository.findByTitleIn(List("Book A", "Book C").asJava)
    assertEquals(Set("Book A", "Book C"), results.map(_.title).toSet)

  @Test
  def testInQueryWithArray(): Unit =
    save("Book A", "Book B", "Book C")

    val results = bookRepository.findByTitleIn(Array("Book B", "Book C"))
    assertEquals(Set("Book B", "Book C"), results.map(_.title).toSet)

  @Test
  def testNotInQuery(): Unit =
    save("Book A", "Book B", "Book C")

    val results = bookRepository.findByTitleNotIn(List("Book A").asJava)
    assertEquals(Set("Book B", "Book C"), results.map(_.title).toSet)

  @Test
  def testTitleProjection(): Unit =
    save("Book A", "Book A", "Book B")

    // Nitrite does not remove the duplicates
    assertEquals(List("Book A", "Book A", "Book B"), bookRepository.findDistinctTitle().sorted)

  @Test
  def testCountByAssociation(): Unit =
    val author = authorRepository.save(Author("Stephen King"))
    val books = List(Book("The Stand"), Book("The Shining"))
    books.foreach(_.author = author)
    bookRepository.saveAll(books.asJava)

    assertEquals(2, bookRepository.countByAuthorId(author.id))

  @Test
  def testAggregateFunction(): Unit =
    save("The Stand", "The Shining", "Different Book")

    assertEquals(1, bookRepository.countByTitle("The Stand"))
    assertEquals(0, bookRepository.countByTitle("Non-existent"))

  private def save(titles: String*): Unit =
    bookRepository.saveAll(titles.map(Book(_)).asJava)
