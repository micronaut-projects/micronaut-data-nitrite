package example

import io.micronaut.core.propagation.PropagatedContext
import io.micronaut.transaction.{TransactionDefinition, TransactionOperations}
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

import java.util.concurrent.CompletableFuture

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

  // tag::transaction-other-thread[]
  @Transactional
  def saveOnAnotherThread(title: String): Unit =
    val save: Runnable = () => bookRepository.save(Book(title))
    val task = PropagatedContext.wrapCurrent(save) // <1>
    CompletableFuture.runAsync(task).join() // <2>
  // end::transaction-other-thread[]

  @Transactional(propagation = TransactionDefinition.Propagation.NOT_SUPPORTED)
  def logWithoutTransaction(title: String): Unit =
    bookRepository.save(Book(title))
