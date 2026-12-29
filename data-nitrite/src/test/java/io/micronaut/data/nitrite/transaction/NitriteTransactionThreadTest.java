package io.micronaut.data.nitrite.transaction;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.annotation.Requires;
import io.micronaut.aop.InvocationContext;
import io.micronaut.core.convert.value.ConvertibleValues;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.core.type.Argument;
import io.micronaut.data.event.EntityEventContext;
import io.micronaut.data.event.EntityEventListener;
import io.micronaut.data.exceptions.DataAccessException;
import io.micronaut.data.model.runtime.DeleteBatchOperation;
import io.micronaut.data.model.runtime.DeleteOperation;
import io.micronaut.data.model.runtime.StoredQuery;
import io.micronaut.data.nitrite.model.DatasourceRecord;
import io.micronaut.data.nitrite.repository.PrimaryDatasourceRepository;
import io.micronaut.data.nitrite.repository.SecondaryDatasourceRepository;
import io.micronaut.data.operations.RepositoryOperations;
import io.micronaut.inject.qualifiers.Qualifiers;
import io.micronaut.transaction.TransactionDefinition;
import io.micronaut.transaction.TransactionDefinition.Propagation;
import io.micronaut.transaction.TransactionStatus;
import io.micronaut.transaction.exceptions.UnexpectedRollbackException;
import io.micronaut.transaction.support.DefaultTransactionDefinition;
import io.micronaut.transaction.support.TransactionSynchronization;
import jakarta.inject.Singleton;
import org.dizitart.no2.transaction.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
            "micronaut.nitrite.secondary.storage-mode", "MVSTORE",
            "test.nitrite.transaction-threads", true));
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
    void rejectsOverlappingWritesInTheSameTransaction() {
        BlockingWriteListener listener = context.getBean(BlockingWriteListener.class);
        save("original");
        transactions.executeWrite(status -> {
            Runnable firstWrite = PropagatedContext.wrapCurrent(() -> {
                save("hold write");
            });
            CompletableFuture<Void> first = CompletableFuture.runAsync(firstWrite, executor);
            try {
                await(listener.entered);
                assertThrows(DataAccessException.class, () -> save("overlapping"));
                // A separate datasource can still write independently.
                secondary.save(new DatasourceRecord("independent"));
                DataAccessException error = assertThrows(DataAccessException.class,
                    () -> repository.findAndRename("original", "overlapping rename"));
                assertEquals("Cannot execute overlapping writes in the same Nitrite transaction", error.getMessage());
            } finally {
                listener.release.countDown();
                first.orTimeout(10, TimeUnit.SECONDS).join();
            }
            save("sequential");
            assertEquals(1, repository.findAndRename("original", "sequential rename"));
            return null;
        });

        assertEquals(1, count("hold write"));
        assertEquals(0, count("overlapping"));
        assertEquals(1, count("sequential"));
        assertEquals(0, count("overlapping rename"));
        assertEquals(1, count("sequential rename"));
        assertEquals(1, secondary.findByLabel("independent").size());
    }

    @Test
    void commitWaitsForAWriteInProgress() {
        BlockingWriteListener listener = context.getBean(BlockingWriteListener.class);
        CompletableFuture<Void> transaction = CompletableFuture.runAsync(() -> transactions.executeWrite(status -> {
            CompletableFuture.runAsync(PropagatedContext.wrapCurrent(() -> {
                save("hold write");
            }), executor);
            await(listener.entered);
            return null;
        }));
        try {
            await(listener.entered);
            assertThrows(TimeoutException.class, () -> transaction.get(500, TimeUnit.MILLISECONDS));
        } finally {
            listener.release.countDown();
        }
        transaction.orTimeout(10, TimeUnit.SECONDS).join();

        assertEquals(1, count("hold write"));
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
    void deleteAllRollsBack() {
        save("committed");

        transactions.executeWrite(status -> {
            save("pending");
            repository.deleteAll();
            assertEquals(0, repository.count());
            assertEquals(1, countOutside("committed"));
            status.setRollbackOnly();
            return null;
        });

        assertEquals(1, count("committed"));
        assertEquals(0, count("pending"));
    }

    @Test
    void deleteAllCommitsOnlyTheRowsItSaw() {
        save("committed");

        transactions.executeWrite(status -> {
            save("pending");
            repository.deleteAll();
            assertEquals(0, repository.count());
            CompletableFuture.supplyAsync(() -> save("inserted later"), executor).join();
            return null;
        });

        assertEquals(0, count("committed"));
        assertEquals(0, count("pending"));
        assertEquals(1, count("inserted later"));
    }

    @Test
    void deleteAllOnAnEmptyCollectionKeepsLaterInserts() {
        transactions.executeWrite(status -> {
            repository.deleteAll();
            CompletableFuture.supplyAsync(() -> save("inserted later"), executor).join();
            return null;
        });

        assertEquals(1, count("inserted later"));
    }

    @Test
    void batchDeleteAllRollsBack() {
        RepositoryOperations operations = context.getBean(RepositoryOperations.class, Qualifiers.byName("primary"));
        save("committed");

        transactions.executeWrite(status -> {
            save("pending");
            assertEquals(2L, operations.deleteAll(new DeleteEverything()).orElseThrow());
            assertEquals(0, repository.count());
            status.setRollbackOnly();
            return null;
        });
        assertEquals(1, repository.count());

        assertEquals(1L, operations.deleteAll(new DeleteEverything()).orElseThrow());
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
            assertEquals(1, count("there"));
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
            // The thread keeps nothing of the transaction. It runs its tasks in order, so countOutside sees this save.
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

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS), "Timed out waiting for the write");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    /**
     * The batch form of delete-all, which generated repositories replace with a query.
     */
    private record DeleteEverything() implements DeleteBatchOperation<DatasourceRecord> {
        @Override
        public boolean all() {
            return true;
        }

        @Override
        public String getName() {
            return "deleteAll";
        }

        @Override
        public Class<DatasourceRecord> getRootEntity() {
            return DatasourceRecord.class;
        }

        @Override
        public Class<?> getRepositoryType() {
            return PrimaryDatasourceRepository.class;
        }

        @Override
        public Argument<DatasourceRecord> getResultArgument() {
            return Argument.of(DatasourceRecord.class);
        }

        @Override
        public StoredQuery<DatasourceRecord, ?> getStoredQuery() {
            return null;
        }

        @Override
        public InvocationContext<?, ?> getInvocationContext() {
            return null;
        }

        @Override
        public ConvertibleValues<Object> getAttributes() {
            return ConvertibleValues.empty();
        }

        @Override
        public List<DeleteOperation<DatasourceRecord>> split() {
            return List.of();
        }

        @Override
        public Iterator<DatasourceRecord> iterator() {
            return Collections.emptyIterator();
        }
    }

    @Singleton
    @Requires(property = "test.nitrite.transaction-threads")
    static class BlockingWriteListener implements EntityEventListener<DatasourceRecord> {
        private final CountDownLatch entered = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);

        @Override
        public boolean prePersist(EntityEventContext<DatasourceRecord> event) {
            if ("hold write".equals(event.getEntity().getLabel())) {
                entered.countDown();
                await(release);
            }
            return true;
        }
    }
}
