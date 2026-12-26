package example

import io.micronaut.context.ApplicationContext
import io.micronaut.data.exceptions.OptimisticLockException
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertThrows, assertTrue}
import org.junit.jupiter.api.{AfterEach, Test}

import java.io.ByteArrayOutputStream
import scala.jdk.CollectionConverters.*

/** Runs the examples of the guide that show how to call a repository. */
@MicronautTest(transactional = false)
class UsageExamplesTest(
  beanContext: ApplicationContext,
  authors: AuthorRepository,
  books: BookRepository,
  students: StudentRepository,
  people: PersonRepository,
  projects: ProjectRepository,
  versionedBooks: VersionedBookRepository,
  temporalBooks: VersionedBookTemporalRepository,
  auditBooks: AuditBookRepository
):

  @AfterEach
  def cleanup(): Unit =
    for repository <- List(authors, books, students, people, projects, versionedBooks, temporalBooks, auditBooks) do
      repository.deleteAll()

  @Test
  def testBookExamples(): Unit =
    val example = beanContext.getBean(classOf[BookRepositoryExample])
    example.crud()
    assertEquals(0, books.count())

    example.cascadePersist(authors)
    assertEquals(Set("The Stand", "Pet Cemetery"), books.findAll().asScala.map(_.title).toSet)
    books.deleteAll()

    example.manyToMany()
    assertEquals("""The Roman Triumph: Ivone
                   |Pompeii: Ivone, Peter""".stripMargin.linesIterator.toSet, sortedNames(output(example.fetchManyToMany())))

    example.batchOperations()
    assertEquals(5, books.count())

  @Test
  def testNamedDatasource(): Unit =
    val transactions = beanContext.getBean(classOf[BookRepositoryExample]).namedDatasourceTransactions(beanContext)
    transactions.executeWrite { status =>
      auditBooks.save(Book("The Stand"))
      status.setRollbackOnly()
      null
    }
    assertEquals(0, auditBooks.count())

    auditBooks.save(Book("The Stand"))
    assertEquals(1, auditBooks.count())
    assertEquals(0, books.count())

  @Test
  def testAuthorExamples(): Unit =
    val author = Author("Stephen King")
    val book = Book("The Stand")
    book.author = author
    author.books.add(book)
    authors.save(author)

    val example = beanContext.getBean(classOf[AuthorRepositoryExample])
    example.joinUsage()
    assertEquals("Stephen King: The Stand", output(example.fetchOneToMany()).strip)

  @Test
  def testPersonExamples(): Unit =
    people.saveAll(List(Person("Denis", 25), Person("Josh", 35)).asJava)

    val example = beanContext.getBean(classOf[PersonRepositoryExample])
    example.query()
    example.sortingAndPagination()
    example.delete()
    assertEquals(List("Josh"), people.findAll().asScala.map(_.name).toList)

    people.save(Person("Denis", 25))
    example.update()
    assertEquals(Set("Josh", "Steven"), people.findAll().asScala.map(_.name).toSet)

  @Test
  def testProjectExample(): Unit =
    beanContext.getBean(classOf[ProjectRepositoryExample]).useEmbeddedId()
    assertEquals(0, projects.count())

  @Test
  def testVersionedExamples(): Unit =
    val example = VersionedBookExample()
    val id = example.saveNewVersionedBook(versionedBooks).id
    example.updateWithOptimisticLocking(versionedBooks, id)
    example.saveExistingVersionedBook(versionedBooks, id)
    val current = versionedBooks.findById(id).orElseThrow()
    assertEquals("Updated Title", current.title)
    assertEquals(2L, current.version)

    example.partialUpdateWithVersion(versionedBooks, id, 2)
    assertEquals("New Title", versionedBooks.findById(id).orElseThrow().title)
    assertThrows(classOf[OptimisticLockException], () => example.partialDeleteWithVersion(versionedBooks, id, 1))
    example.partialDeleteWithVersion(versionedBooks, id, versionedBooks.findById(id).orElseThrow().version)
    assertEquals(0, versionedBooks.count())

    val temporal = temporalBooks.save(VersionedBookTemporal("Initial"))
    example.temporalVersionUpdate(temporalBooks, temporal.id, temporal.version)
    assertEquals("New Title", temporalBooks.findById(temporal.id).orElseThrow().title)

  @Test
  def testSpatialExamples(): Unit =
    val noArguments = Array.empty[String]
    assertEquals("Near results: 0", output(SpatialExample.main(noArguments)).strip)
    assertEquals("Within results: 0", output(WithinExample.main(noArguments)).strip)
    assertEquals("Intersects results: 0", output(IntersectsExample.main(noArguments)).strip)
    GeometryTypesExample.main(noArguments)

  private def output(block: => Unit): String =
    val out = ByteArrayOutputStream()
    Console.withOut(out)(block)
    out.toString

  /** The lines of the output, with the names after the colon in alphabetical order. */
  private def sortedNames(output: String): Set[String] =
    output.linesIterator.map { line =>
      val Array(title, names) = line.split(": "): @unchecked
      s"$title: ${names.split(", ").sorted.mkString(", ")}"
    }.toSet
