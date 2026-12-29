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
package io.micronaut.data.nitrite.transaction;

import io.micronaut.core.annotation.Internal;
import io.micronaut.data.exceptions.DataAccessException;

import org.dizitart.no2.collection.NitriteCollection;
import org.dizitart.no2.transaction.Transaction;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Transaction context holder that provides transaction-aware collection and repository access.
 *
 * @since 5.2.0
 */
@Internal
public class NitriteTransactionContext {

    private final Transaction transaction;
    private final boolean readOnly;
    private final ReentrantLock writeLock = new ReentrantLock();
    private volatile boolean completed;

  /**
   * Create a new transaction context.
   *
   * @param transaction the active transaction
   */
  public NitriteTransactionContext(Transaction transaction) {
      this(transaction, false);
  }

  /**
   * Create a transaction context with its write policy.
   *
   * @param transaction the active transaction
   * @param readOnly whether repository writes are forbidden
   * @since 5.2.0
   */
  public NitriteTransactionContext(Transaction transaction, boolean readOnly) {
      this.transaction = transaction;
      this.readOnly = readOnly;
  }

  /**
   * Returns whether this transaction forbids repository writes.
   *
   * @return whether the transaction is read-only
   * @since 5.2.0
   */
  public boolean isReadOnly() {
      return readOnly;
  }

  /**
   * Returns whether the transaction was committed or rolled back.
   *
   * @return whether the transaction has ended
   * @since 5.2.0
   */
  public boolean isCompleted() {
      return completed;
  }

  /**
   * Runs one repository write. Nitrite appends to its transaction journal, a plain linked list,
   * after releasing its collection lock, so the entire write must stay within this guard.
   * Same-thread cascades can reenter.
   *
   * <p>Commit and rollback wait for the same guard. Nitrite drains the journal under a different
   * lock, so a write that overlaps commit could append after the drain and be lost silently.
   *
   * @param write the repository write
   * @param <T> the result type
   * @return the write result
   */
  public <T> T executeWrite(Supplier<T> write) {
      if (readOnly) {
          throw new DataAccessException("Cannot execute a write operation in a read-only Nitrite transaction");
      }
      if (!writeLock.tryLock()) {
          throw new DataAccessException("Cannot execute overlapping writes in the same Nitrite transaction");
      }
      try {
          if (completed) {
              throw new DataAccessException("Cannot execute a write operation after the Nitrite transaction has ended");
          }
          return write.get();
      } finally {
          writeLock.unlock();
      }
  }

  final void commit() {
      end(transaction::commit);
  }

  final void rollback() {
      end(transaction::rollback);
  }

  private void end(Runnable ending) {
      writeLock.lock();
      try {
          ending.run();
      } finally {
          completed = true;
          writeLock.unlock();
      }
  }

    /**
   * Get the active transaction.
   *
   * @return the transaction
   */
  public Transaction getTransaction() {
    return transaction;
  }

  /**
   * Get a collection from the transaction.
   *
   * @param name the collection name
   * @return the transaction-aware collection
   */
  public NitriteCollection getCollection(String name) {
    return transaction.getCollection(name);
  }
}
