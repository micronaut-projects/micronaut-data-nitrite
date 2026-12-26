package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{AfterEach, Test}

import scala.jdk.CollectionConverters.*

@MicronautTest(transactional = false)
class ManyToManyTest(bookRepository: BookRepository, studentRepository: StudentRepository):

  @AfterEach
  def cleanup(): Unit =
    bookRepository.deleteAll()
    studentRepository.deleteAll()

  @Test
  def testManyToManySave(): Unit =
    val peter = Student("Peter")
    val ivone = Student("Ivone")
    studentRepository.saveAll(List(peter, ivone).asJava)

    val romanTriumph = Book("The Roman Triumph")
    romanTriumph.students.add(ivone)
    val pompeii = Book("Pompeii")
    pompeii.students.add(peter)
    pompeii.students.add(ivone)
    bookRepository.saveAll(List(romanTriumph, pompeii).asJava)

    assertEquals(1, bookRepository.findById(romanTriumph.id).orElseThrow().students.size)
    assertEquals(2, bookRepository.findById(pompeii.id).orElseThrow().students.size)

  @Test
  def testManyToManyFindStudentWithBooks(): Unit =
    val peter = Student("Peter")
    studentRepository.save(peter)
    val book = Book("Pompeii")
    book.students.add(peter)
    bookRepository.save(book)

    val found = studentRepository.findByName("Peter").orElseThrow()
    assertEquals("Peter", found.name)
    assertEquals(List("Pompeii"), found.books.asScala.map(_.title).toList)
