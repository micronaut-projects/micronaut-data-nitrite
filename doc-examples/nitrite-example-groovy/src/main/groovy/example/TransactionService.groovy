package example

import io.micronaut.core.propagation.PropagatedContext
import io.micronaut.transaction.TransactionDefinition
import io.micronaut.transaction.TransactionOperations
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

import java.util.concurrent.CompletableFuture

@Singleton
class TransactionService {

  private final BookRepository bookRepository
  private final TransactionOperations<?> transactionOperations

  TransactionService(
      BookRepository bookRepository, TransactionOperations<?> transactionOperations) {
    this.bookRepository = bookRepository
    this.transactionOperations = transactionOperations
  }

  // tag::transaction-managed[]
  @Transactional
  void saveBook(String title) {
    bookRepository.save(new Book(title))
  }
  // end::transaction-managed[]

  // tag::transaction-manual-rollback[]
  @Transactional
  void saveAndRollback(String title) {
    bookRepository.save(new Book(title))
    transactionOperations.executeWrite { status ->
      status.setRollbackOnly()
      null
    }
  }
  // end::transaction-manual-rollback[]

  // tag::transaction-other-thread[]
  @Transactional
  void saveOnAnotherThread(String title) {
    Runnable task = PropagatedContext.wrapCurrent({ // <1>
      bookRepository.save(new Book(title))
    } as Runnable)
    CompletableFuture.runAsync(task).join() // <2>
  }
  // end::transaction-other-thread[]

  @Transactional(propagation = TransactionDefinition.Propagation.NOT_SUPPORTED)
  void logWithoutTransaction(String title) {
    bookRepository.save(new Book(title))
  }
}
