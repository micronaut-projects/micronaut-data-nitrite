package io.micronaut.data.nitrite.transaction;

import io.micronaut.context.ApplicationContext;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.data.exceptions.DataAccessException;
import io.micronaut.data.nitrite.model.DatasourceRecord;
import io.micronaut.data.nitrite.repository.PrimaryDatasourceRepository;
import io.micronaut.data.nitrite.repository.SecondaryDatasourceRepository;
import io.micronaut.inject.qualifiers.Qualifiers;
import io.micronaut.transaction.TransactionDefinition;
import io.micronaut.transaction.TransactionDefinition.Propagation;
import io.micronaut.transaction.TransactionStatus;
import io.micronaut.transaction.exceptions.UnexpectedRollbackException;
import io.micronaut.transaction.support.DefaultTransactionDefinition;
import io.micronaut.transaction.support.TransactionSynchronization;
import org.dizitart.no2.transaction.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Repository calls on another thread that carries the propagated context of a transaction.
 */
class NitriteTransactionThreadTest {

    private ApplicationContext context;
    private ExecutorService executor;
    private PrimaryDatasourceRepository repository;
    private SecondaryDatasourceRepository secondary;
    private NitriteTransactionOperations transactions;

    @BeforeEach
    void start() {
        context = ApplicationContext.run(Map.of(
            "micronaut.nitrite.primary.storage-mode", "MVSTORE",
            "micronaut.nitrite.secondary.storage-mode", "MVSTORE"));
        executor = Executors.newSingleThreadExecutor();
        repository = context.getBean(PrimaryDatasourceRepository.class);
        secondary = context.getBean(SecondaryDatasourceRepository.class);
        transactions = context.getBean(NitriteTransactionOperations.class, Qualifiers.byName("primary"));
    }

    @AfterEach
    void stop() {
        executor.shutdownNow();
        context.close();
    }

    @Test
    void commit() {
        transactions.executeWrite(status -> {
            save("here");
            onOtherThread(() -> {
                assertEquals(1, count("here"));
                save("there");
            });
            assertEquals(1, count("there"));
            assertEquals(0, countOutside("here"));
            assertEquals(0, countOutside("there"));
            return null;
        });

        assertEquals(1, count("here"));
        assertEquals(1, count("there"));
    }

    @Test
    void rollback() {
        assertThrows(IllegalStateException.class, () -> transactions.executeWrite(status -> {
            save("here");
            onOtherThread(() -> save("there"));
            throw new IllegalStateException();
        }));

        assertEquals(0, repository.count());
    }

    @Test
    void rollbackOnly() {
        transactions.executeWrite(status -> {
            save("here");
            onOtherThread(() -> save("there"));
            status.setRollbackOnly();
            return null;
        });

        assertEquals(0, repository.count());
    }

    @Test
    void rollbackOnlyOfTheOtherThread() {
        assertThrows(UnexpectedRollbackException.class, () -> transactions.executeWrite(status -> {
            save("here");
            onOtherThread(() -> transactions.executeWrite(participating -> {
                save("there");
                participating.setRollbackOnly();
                return null;
            }));
            return null;
        }));

        assertEquals(0, repository.count());
    }

    @Test
    void readOnly() {
        CompletionException e = assertThrows(CompletionException.class, () -> transactions.executeRead(status -> {
            onOtherThread(() -> save("there"));
            return null;
        }));

        assertInstanceOf(DataAccessException.class, e.getCause());
        assertEquals(0, repository.count());
    }

    @Test
    void requiresNew() {
        transactions.executeWrite(status -> {
            onOtherThread(() -> {
                transactions.execute(new DefaultTransactionDefinition(Propagation.REQUIRES_NEW), independent -> save("independent"));
                save("there");
            });
            // The thread keeps nothing of the transaction
            executor.submit(() -> save("unrelated"));
            assertEquals(1, countOutside("unrelated"));
            assertEquals(1, countOutside("independent"));
            save("here");
            status.setRollbackOnly();
            return null;
        });

        assertEquals(1, count("independent"));
        assertEquals(1, count("unrelated"));
        assertEquals(2, repository.count());
    }

    @Test
    void notSupported() {
        transactions.executeWrite(status -> {
            onOtherThread(() -> {
                transactions.execute(new DefaultTransactionDefinition(Propagation.NOT_SUPPORTED), none -> save("outside"));
                save("there");
            });
            status.setRollbackOnly();
            return null;
        });

        assertEquals(1, count("outside"));
        assertEquals(1, repository.count());
    }

    @Test
    void severalDatasources() {
        NitriteTransactionOperations others = context.getBean(NitriteTransactionOperations.class, Qualifiers.byName("secondary"));
        transactions.executeWrite(status -> {
            onOtherThread(() -> {
                save("there");
                secondary.save(new DatasourceRecord("no transaction"));
            });
            others.executeWrite(other -> {
                onOtherThread(() -> {
                    save("there");
                    secondary.save(new DatasourceRecord("there"));
                });
                return null;
            });
            status.setRollbackOnly();
            return null;
        });

        assertEquals(0, repository.count());
        assertEquals(1, secondary.findByLabel("no transaction").size());
        assertEquals(1, secondary.findByLabel("there").size());
    }

    @Test
    void contextOutlivesTheTransaction() {
        PropagatedContext committed = transactions.executeWrite(status -> {
            save("here");
            return PropagatedContext.get();
        });
        PropagatedContext rolledBack = transactions.executeWrite(status -> {
            save("rolled back");
            status.setRollbackOnly();
            return PropagatedContext.get();
        });

        committed.propagate(() -> save("after commit"));
        CompletableFuture.runAsync(() -> rolledBack.propagate(() -> save("after rollback")), executor).join();

        assertEquals(1, count("here"));
        assertEquals(1, count("after commit"));
        assertEquals(1, count("after rollback"));
        assertEquals(3, repository.count());
    }

    @Test
    void synchronizations() {
        transactions.executeWrite(status -> {
            status.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void beforeCommit(boolean readOnly) {
                    save("before commit");
                    assertEquals(0, countOutside("before commit"));
                }

                @Override
                public void afterCommit() {
                    save("after commit");
                    assertEquals(1, countOutside("after commit"));
                }
            });
            return null;
        });

        assertEquals(1, count("before commit"));
        assertEquals(1, count("after commit"));
    }

    @Test
    void openedByHand() {
        DefaultNitriteTransactionOperations manager = (DefaultNitriteTransactionOperations) transactions;

        TransactionStatus<Session> committed = manager.getTransaction(TransactionDefinition.DEFAULT);
        committed.propagate(() -> {
            save("committed");
            onOtherThread(() -> save("committed there"));
        });
        assertEquals(0, repository.count());
        manager.commit(committed);

        TransactionStatus<Session> rolledBack = manager.getTransaction(TransactionDefinition.DEFAULT);
        rolledBack.propagate(() -> {
            save("rolled back");
            onOtherThread(() -> save("rolled back there"));
        });
        manager.rollback(rolledBack);

        TransactionStatus<Session> readOnly = manager.getTransaction(TransactionDefinition.READ_ONLY);
        assertThrows(DataAccessException.class, () -> readOnly.propagate(() -> {
            save("read-only");
        }));
        manager.rollback(readOnly);

        assertEquals(1, count("committed"));
        assertEquals(1, count("committed there"));
        assertEquals(2, repository.count());
    }

    private DatasourceRecord save(String label) {
        return repository.save(new DatasourceRecord(label));
    }

    private int count(String label) {
        return repository.findByLabel(label).size();
    }

    /**
     * Counts on another thread that doesn't carry the context.
     */
    private int countOutside(String label) {
        return CompletableFuture.supplyAsync(() -> count(label), executor).join();
    }

    private void onOtherThread(Runnable work) {
        CompletableFuture.runAsync(PropagatedContext.wrapCurrent(work), executor).join();
    }
}
