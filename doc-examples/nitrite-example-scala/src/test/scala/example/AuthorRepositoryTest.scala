package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertNotNull}
import org.junit.jupiter.api.{AfterEach, Test}

@MicronautTest(transactional = false)
class AuthorRepositoryTest(authorRepository: AuthorRepository, bookRepository: BookRepository):

  @AfterEach
  def cleanup(): Unit =
    authorRepository.deleteAll()
    bookRepository.deleteAll()

  @Test
  def testCascadePersist(): Unit =
    val author = saveAuthor("The Stand", "The Shining")

    assertNotNull(author.id)
    author.books.forEach(book => assertNotNull(book.id))
    val saved = authorRepository.findById(author.id).orElseThrow()
    assertEquals("Stephen King", saved.name)
    assertEquals(2, saved.books.size)

  @Test
  def testJoinFetch(): Unit =
    val author = saveAuthor("The Stand")

    val books = authorRepository.findById(author.id).orElseThrow().books
    assertEquals(1, books.size)
    assertEquals("The Stand", books.iterator.next.title)

  @Test
  def testSearchByNameWithJoin(): Unit =
    saveAuthor("The Stand")

    assertEquals(1, authorRepository.searchByName("Stephen King").orElseThrow().books.size)

  @Test
  def testReverseLookupByBookTitle(): Unit =
    val author = saveAuthor("The Stand")

    assertEquals(author.id, authorRepository.findByBooksTitle("The Stand").orElseThrow().id)

  private def saveAuthor(titles: String*): Author =
    val author = Author("Stephen King")
    for title <- titles do
      val book = Book(title)
      book.author = author
      author.books.add(book)
    authorRepository.save(author)
