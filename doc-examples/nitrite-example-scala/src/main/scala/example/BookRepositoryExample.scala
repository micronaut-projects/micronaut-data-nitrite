package example

import io.micronaut.context.BeanContext
import io.micronaut.data.nitrite.transaction.NitriteTransactionOperations
import io.micronaut.inject.qualifiers.Qualifiers
import jakarta.inject.Singleton

// tag::many-to-many-fetch[]
// tag::batch-operations[]
// tag::manyToMany[]
import scala.jdk.CollectionConverters.*

// end::manyToMany[]
// end::batch-operations[]
// end::many-to-many-fetch[]

/** The usage examples of the guide, run by `UsageExamplesTest`. */
// tag::inject[]
@Singleton
class BookRepositoryExample(bookRepository: BookRepository, studentRepository: StudentRepository):
  // end::inject[]

  def namedDatasourceTransactions(beanContext: BeanContext): NitriteTransactionOperations =
    // tag::named-datasource-transactions[]
    val auditTransactions =
      beanContext.getBean(classOf[NitriteTransactionOperations], Qualifiers.byName("audit"))
    // end::named-datasource-transactions[]
    auditTransactions

  def crud(): Unit =
    // tag::save[]
    val book = Book("The Stand")
    bookRepository.save(book)
    // end::save[]

    // tag::read[]
    val found = bookRepository.findById(book.id).orElseThrow()
    // end::read[]

    // tag::update[]
    bookRepository.update(book.id, "Changed")
    // end::update[]

    // tag::delete[]
    bookRepository.deleteById(book.id)
    // end::delete[]

  // tag::cascade-persist[]
  def cascadePersist(authorRepository: AuthorRepository): Unit =
    val author = Author("Stephen King")

    val book1 = Book("The Stand")
    book1.author = author

    val book2 = Book("Pet Cemetery")
    book2.author = author

    author.books.add(book1)
    author.books.add(book2)

    // With Cascade.PERSIST, saving the author also saves the books
    authorRepository.save(author)
  // end::cascade-persist[]

  // tag::manyToMany[]
  def manyToMany(): Unit =
    // Create students
    val student1 = Student("Peter")
    val student2 = Student("Ivone")
    studentRepository.saveAll(List(student1, student2).asJava)

    // Create books with students (MANY_TO_MANY)
    val book1 = Book("The Roman Triumph")
    book1.students.add(student2)

    val book2 = Book("Pompeii")
    book2.students.add(student1)
    book2.students.add(student2)

    bookRepository.saveAll(List(book1, book2).asJava)
  // end::manyToMany[]

  // tag::many-to-many-fetch[]
  def fetchManyToMany(): Unit =
    val books = bookRepository.findAll().asScala // <1>

    for book <- books do
      val students = book.students.asScala // <2>
      println(s"${book.title}: ${students.map(_.name).mkString(", ")}")
  // end::many-to-many-fetch[]

  // tag::batch-operations[]
  def batchOperations(): Unit =
    val books = List(
      Book("Book 1"),
      Book("Book 2"),
      Book("Book 3")
    )
    bookRepository.saveAll(books.asJava) // Single batch operation
  // end::batch-operations[]
