package example

import io.micronaut.transaction.{TransactionDefinition, TransactionOperations}
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
class TransactionService(bookRepository: BookRepository, transactionOperations: TransactionOperations[?]):

  // tag::transaction-managed[]
  @Transactional
  def saveBook(title: String): Unit =
    bookRepository.save(Book(title))
  // end::transaction-managed[]

  // tag::transaction-manual-rollback[]
  @Transactional
  def saveAndRollback(title: String): Unit =
    bookRepository.save(Book(title))
    transactionOperations.executeWrite { status =>
      status.setRollbackOnly()
      null
    }
  // end::transaction-manual-rollback[]

  @Transactional(propagation = TransactionDefinition.Propagation.NOT_SUPPORTED)
  def logWithoutTransaction(title: String): Unit =
    bookRepository.save(Book(title))
