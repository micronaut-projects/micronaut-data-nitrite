/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.data.nitrite.nativeverification;

import io.micronaut.context.ApplicationContext;
import io.micronaut.context.exceptions.BeanInstantiationException;
import io.micronaut.core.propagation.PropagatedContext;
import io.micronaut.data.event.EntityEventContext;
import io.micronaut.data.event.EntityEventListener;
import io.micronaut.data.exceptions.DataAccessException;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.model.Sort;
import io.micronaut.data.nitrite.conf.NitriteConfiguration;
import io.micronaut.data.nitrite.spi.NitriteProviders;
import io.micronaut.data.nitrite.spi.NitriteStoreProvider;
import io.micronaut.data.nitrite.transaction.NitriteTransactionOperations;
import io.micronaut.transaction.TransactionDefinition.Propagation;
import io.micronaut.transaction.support.DefaultTransactionDefinition;
import jakarta.inject.Singleton;
import org.dizitart.no2.Nitrite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Tests repository behavior, transactions, store selection and persistence in JVM and native processes. */
class NativeRepositoryTest {
    @TempDir
    Path directory;

    @Test
    void inMemoryRepositoryQueriesAndTransactions() {
        try (ApplicationContext context = context("IN_MEMORY", "")) {
            exerciseRepository(context);
        }
    }

    @Test
    void mvStoreTransactionsAndRecordsAfterReopening() {
        assumeTrue(selected("mvstore"));
        verifyPersistence("MVSTORE");
    }

    @Test
    void rocksDbTransactionsAndRecordsAfterReopening() {
        assumeTrue(selected("rocksdb"));
        verifyPersistence("ROCKSDB");
    }

    @Test
    void missingStoreProviderFailsClearly() {
        assumeTrue(!selected("mvstore"));
        try (ApplicationContext context = context("MVSTORE", directory.resolve("missing.db").toString())) {
            BeanInstantiationException failure = assertThrows(BeanInstantiationException.class,
                () -> context.getBean(Nitrite.class));
            assertTrue(failure.getMessage().contains("micronaut-data-nitrite-mvstore"));
        }
    }

    @Test
    void selectedProvidersMatchTheRuntimeClasspath() {
        var modes = NitriteProviders.load(NitriteStoreProvider.class).stream()
            .map(NitriteStoreProvider::storageMode).toList();
        assertEquals(selected("mvstore"), modes.contains(NitriteConfiguration.StorageMode.MVSTORE));
        assertEquals(selected("rocksdb"), modes.contains(NitriteConfiguration.StorageMode.ROCKSDB));
    }

    private void verifyPersistence(String mode) {
        String path = directory.resolve(mode + ".db").toString();
        try (ApplicationContext context = context(mode, path)) {
            exerciseRepository(context);
            context.getBean(Nitrite.class).commit();
        }
        try (ApplicationContext context = context(mode, path)) {
            NativeRecordRepository repository = context.getBean(NativeRecordRepository.class);
            assertEquals(2, repository.count());
            assertEquals("updated", repository.findById(1L).orElseThrow().getName());
        }
    }

    private static void exerciseRepository(ApplicationContext context) {
        NativeRecordRepository repository = context.getBean(NativeRecordRepository.class);
        repository.save(new NativeRecord(1L, "first"));
        repository.save(new NativeRecord(2L, "second"));
        assertEquals(1L, repository.findByName("first").getFirst().getId());
        assertEquals(2L, repository.findExplicitly("second").getFirst().getId());
        assertEquals(2L, repository.findAll(Pageable.from(0, 1, Sort.of(Sort.Order.desc("name"))))
            .getContent().getFirst().getId());
        repository.update(new NativeRecord(1L, "updated"));
        assertEquals("updated", repository.findById(1L).orElseThrow().getName());
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            new Transactions(context.getBean(NitriteTransactionOperations.class), repository,
                context.getBean(BlockingWriteListener.class), executor).exercise();
        }
    }

    /**
     * Every transaction behavior the integration promises, on whichever store backs the repository.
     * Starts and ends with the records 1 and 2; what it ends with is written by a transaction, so
     * reopening a persistent store checks a committed delete-all as well.
     */
    private record Transactions(
        NitriteTransactionOperations operations,
        NativeRecordRepository repository,
        BlockingWriteListener listener,
        ExecutorService executor) {

        void exercise() {
            rollsBack();
            commitsWritesOfSeveralThreads();
            rejectsWritesWhenReadOnly();
            keepsAnIndependentTransaction();
            rejectsOverlappingWritesAndCommitsAfterTheLastOne();
            rollsBackDeleteAll();
            deletesOnlyTheRowsItSaw();
            deletesNothingOfAnEmptyCollection();
            operations.executeWrite(status -> {
                repository.deleteAll();
                save(1L, "updated");
                save(2L, "second");
                return null;
            });
            assertIds(1L, 2L);
        }

        private void rollsBack() {
            assertThrows(IllegalStateException.class, () -> operations.executeWrite(status -> {
                save(3L, "rolled back");
                repository.update(new NativeRecord(1L, "rolled back"));
                repository.deleteById(2L);
                throw new IllegalStateException("rollback");
            }));
            operations.executeWrite(status -> {
                save(3L, "rolled back");
                status.setRollbackOnly();
                return null;
            });
            assertIds(1L, 2L);
            assertEquals("updated", repository.findById(1L).orElseThrow().getName());
        }

        private void commitsWritesOfSeveralThreads() {
            operations.executeWrite(status -> {
                save(3L, "here");
                inTransactionOnOtherThread(() -> save(4L, "there")).join();
                assertEquals(4, repository.count());
                assertEquals(2, outside(repository::count));
                return null;
            });
            assertIds(1L, 2L, 3L, 4L);
        }

        private void rejectsWritesWhenReadOnly() {
            assertThrows(DataAccessException.class, () -> operations.executeRead(status -> {
                assertEquals(4, repository.count());
                repository.deleteAll();
                return null;
            }));
            assertIds(1L, 2L, 3L, 4L);
        }

        private void keepsAnIndependentTransaction() {
            operations.executeWrite(status -> {
                save(5L, "rolled back");
                operations.execute(new DefaultTransactionDefinition(Propagation.REQUIRES_NEW),
                    independent -> save(6L, "independent"));
                status.setRollbackOnly();
                return null;
            });
            assertIds(1L, 2L, 3L, 4L, 6L);
        }

        private void rejectsOverlappingWritesAndCommitsAfterTheLastOne() {
            CountDownLatch rejected = new CountDownLatch(1);
            CompletableFuture<Void> transaction = CompletableFuture.runAsync(() -> operations.executeWrite(status -> {
                inTransactionOnOtherThread(() -> save(7L, BlockingWriteListener.HELD));
                await(listener.entered);
                assertThrows(DataAccessException.class, () -> save(8L, "overlapping"));
                rejected.countDown();
                return null;
            }));
            try {
                await(rejected);
                assertThrows(TimeoutException.class, () -> transaction.get(300, TimeUnit.MILLISECONDS));
            } finally {
                listener.release.countDown();
            }
            transaction.orTimeout(10, TimeUnit.SECONDS).join();
            assertIds(1L, 2L, 3L, 4L, 6L, 7L);
        }

        private void rollsBackDeleteAll() {
            operations.executeWrite(status -> {
                save(8L, "pending");
                repository.deleteAll();
                assertEquals(0, repository.count());
                assertEquals(6, outside(repository::count));
                status.setRollbackOnly();
                return null;
            });
            assertIds(1L, 2L, 3L, 4L, 6L, 7L);
        }

        private void deletesOnlyTheRowsItSaw() {
            operations.executeWrite(status -> {
                save(8L, "pending");
                repository.deleteAll();
                outside(() -> save(9L, "inserted later"));
                return null;
            });
            assertIds(9L);
        }

        private void deletesNothingOfAnEmptyCollection() {
            repository.deleteAll();
            operations.executeWrite(status -> {
                repository.deleteAll();
                outside(() -> save(10L, "inserted later"));
                return null;
            });
            assertIds(10L);
        }

        private NativeRecord save(Long id, String name) {
            return repository.save(new NativeRecord(id, name));
        }

        private void assertIds(Long... ids) {
            assertEquals(List.of(ids), repository.findAll().stream().map(NativeRecord::getId).sorted().toList());
        }

        private CompletableFuture<Void> inTransactionOnOtherThread(Runnable work) {
            return CompletableFuture.runAsync(PropagatedContext.wrapCurrent(work), executor);
        }

        /** Runs on a thread that does not carry the transaction. */
        private <T> T outside(Supplier<T> work) {
            return CompletableFuture.supplyAsync(work, executor).join();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS), "Timed out waiting for the write");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    /** Holds one named write open, so that another write and the commit can meet it. */
    @Singleton
    static class BlockingWriteListener implements EntityEventListener<NativeRecord> {
        private static final String HELD = "hold write";

        private final CountDownLatch entered = new CountDownLatch(1);
        private final CountDownLatch release = new CountDownLatch(1);

        @Override
        public boolean prePersist(EntityEventContext<NativeRecord> event) {
            if (HELD.equals(event.getEntity().getName())) {
                entered.countDown();
                await(release);
            }
            return true;
        }
    }

    private static ApplicationContext context(String mode, String path) {
        return ApplicationContext.run(Map.of(
            "micronaut.nitrite.default.storage-mode", mode,
            "micronaut.nitrite.default.db-path", path,
            "micronaut.test.resources.enabled", false));
    }

    private static boolean selected(String backend) {
        String selected = System.getProperty("nitrite.native.backend", "all");
        return selected.equals("all") || selected.equals(backend);
    }
}
