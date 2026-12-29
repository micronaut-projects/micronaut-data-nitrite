package io.micronaut.data.nitrite.tck

import io.micronaut.data.document.tck.AbstractDocumentTransactionSpec
import io.micronaut.data.document.tck.repositories.BookRepository
import io.micronaut.data.exceptions.DataAccessException
import io.micronaut.data.nitrite.transaction.DefaultNitriteTransactionOperations
import io.micronaut.data.nitrite.transaction.NitriteTransactionOperations
import io.micronaut.test.support.TestPropertyProvider
import io.micronaut.transaction.TransactionOperations

class NitriteDocumentTransactionSpec extends AbstractDocumentTransactionSpec implements TestPropertyProvider {

    @Override
    Map<String, String> getProperties() {
        return [
            'micronaut.data.nitrite.in-memory': 'true'
        ]
    }

    @Override
    Class<? extends BookRepository> getBookRepositoryClass() {
        return NitriteBookRepository.class
    }

    @Override
    protected TransactionOperations getTransactionOperations() {
        return context.getBean(NitriteTransactionOperations)
    }

    @Override
    protected Runnable getNoTxCheck() {
        DefaultNitriteTransactionOperations operations = context.getBean(DefaultNitriteTransactionOperations)
        return new Runnable() {
            @Override
            void run() {
                assert operations.findTransactionContext() == null
            }
        }
    }

    @Override
    boolean cannotInsertInReadOnlyTx(Exception e) {
        return e instanceof DataAccessException && e.message.contains("read-only Nitrite transaction")
    }

    @Override
    boolean supportsModificationInNonTransaction() {
        return true
    }
}
