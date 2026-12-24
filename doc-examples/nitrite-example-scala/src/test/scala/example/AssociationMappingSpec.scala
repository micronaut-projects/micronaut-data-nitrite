package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertNotNull}
import org.junit.jupiter.api.{AfterEach, Test}

import scala.jdk.CollectionConverters.*

@MicronautTest(transactional = false)
class AssociationMappingSpec(
  authorRepository: AuthorRepository,
  bookRepository: BookRepository,
  customerRepository: CustomerRepository
):

  @AfterEach
  def cleanup(): Unit =
    authorRepository.deleteAll()
    bookRepository.deleteAll()
    customerRepository.deleteAll()

  @Test
  def testOneToManyWithCascadePersist(): Unit =
    val author = authorWithBooks("The Stand", "The Shining")

    // Save author - books should be cascaded
    authorRepository.save(author)

    assertNotNull(author.id)
    author.books.forEach(book => assertNotNull(book.id))
    assertEquals(2, authorRepository.findById(author.id).orElseThrow().books.size)

  @Test
  def testManyToOneAssociation(): Unit =
    val author = Author("Stephen King")
    authorRepository.save(author)

    val book = Book("The Stand")
    book.author = author
    bookRepository.save(book)

    assertNotNull(book.id)
    assertEquals("Stephen King", book.author.name)
    assertEquals(List("The Stand"), bookRepository.findByAuthorName("Stephen King").map(_.title))

  // tag::embedded-address-usage[]
  @Test
  def testEmbeddedAddress(): Unit =
    val address = Address("123 Main St", "New York", "10001")
    val customer = customerRepository.save(Customer("Jane Doe", address))

    val saved = customerRepository.findById(customer.id).orElseThrow()
    assertEquals("123 Main St", saved.address.street)
    assertEquals("New York", saved.address.city)
    assertEquals("10001", saved.address.zipCode)
  // end::embedded-address-usage[]

  @Test
  def testBidirectionalAssociation(): Unit =
    val author = authorWithBooks("The Stand")
    authorRepository.save(author)

    assertEquals(1, authorRepository.findById(author.id).orElseThrow().books.size)
    val savedBook = bookRepository.findById(author.books.iterator.next.id).orElseThrow()
    assertEquals("Stephen King", savedBook.author.name)

  @Test
  def testJoinFetch(): Unit =
    authorRepository.save(authorWithBooks("The Stand", "The Shining"))

    // Find with @Join - books should be eagerly fetched
    val found = authorRepository.searchByName("Stephen King").orElseThrow()
    assertEquals(Set("The Stand", "The Shining"), found.books.asScala.map(_.title).toSet)

  @Test
  def testReverseLookup(): Unit =
    authorRepository.save(authorWithBooks("The Stand"))

    // Reverse lookup: find author by book title
    assertEquals("Stephen King", authorRepository.findByBooksTitle("The Stand").orElseThrow().name)

  @Test
  def testAssociationNavigation(): Unit =
    authorRepository.save(authorWithBooks("The Stand"))

    val books = bookRepository.findAll(BookRepository.Specifications.authorNameEquals("Stephen King"))
    assertEquals(List("The Stand"), books.asScala.map(_.title).toList)

  private def authorWithBooks(titles: String*): Author =
    val author = Author("Stephen King")
    for title <- titles do
      val book = Book(title)
      book.author = author
      author.books.add(book)
    author
