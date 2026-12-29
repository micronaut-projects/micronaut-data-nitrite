package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.transaction.TransactionOperations
import io.micronaut.transaction.exceptions.UnexpectedRollbackException
import org.junit.jupiter.api.Assertions.{assertEquals, assertThrows}
import org.junit.jupiter.api.{AfterEach, Test}

import scala.jdk.CollectionConverters.*

@MicronautTest(transactional = false)
class TransactionServiceTest(
  transactionService: TransactionService,
  bookRepository: BookRepository,
  transactionOperations: TransactionOperations[?]
):

  @AfterEach
  def cleanup(): Unit =
    bookRepository.deleteAll()

  @Test
  def testTransactionalSave(): Unit =
    transactionService.saveBook("Transactional Book")

    assertEquals(List("Transactional Book"), titles)

  @Test
  def testRollback(): Unit =
    assertThrows(classOf[UnexpectedRollbackException], () => transactionService.saveAndRollback("Rolled back Book"))

    assertEquals(Nil, titles)

  @Test
  def testSaveOnAnotherThread(): Unit =
    transactionService.saveOnAnotherThread("Book from another thread")

    assertEquals(List("Book from another thread"), titles)

  @Test
  def testSaveOnAnotherThreadIsRolledBack(): Unit =
    transactionOperations.executeWrite { status =>
      transactionService.saveOnAnotherThread("Rolled back Book")
      status.setRollbackOnly()
      null
    }

    assertEquals(Nil, titles)

  @Test
  def testNonTransactionalOperation(): Unit =
    transactionService.logWithoutTransaction("Non-transactional Book")

    assertEquals(List("Non-transactional Book"), titles)

  private def titles: List[String] = bookRepository.findAll().asScala.map(_.title).toList
