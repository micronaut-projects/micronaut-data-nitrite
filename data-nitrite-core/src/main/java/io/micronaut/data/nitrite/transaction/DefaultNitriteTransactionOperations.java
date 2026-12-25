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

import io.micronaut.data.connection.ConnectionStatus;
import io.micronaut.data.connection.SynchronousConnectionManager;
import io.micronaut.transaction.TransactionDefinition;
import io.micronaut.transaction.exceptions.NoTransactionException;
import io.micronaut.transaction.impl.DefaultTransactionStatus;
import io.micronaut.transaction.support.AbstractDefaultTransactionOperations;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import org.dizitart.no2.transaction.Session;
import org.dizitart.no2.transaction.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default implementation of {@link NitriteTransactionOperations} for Nitrite databases.
 *
 * <p>Extends {@link AbstractDefaultTransactionOperations} to integrate with Micronaut's transaction
 * infrastructure. Uses Nitrite {@link Session} as the connection type.
 *
 * <h2>Lifecycle and Propagation</h2>
 *
 * <p>This manager relies on {@link AbstractDefaultTransactionOperations} to manage the {@link
 * DefaultTransactionStatus} lifecycle. It uses {@link NitriteConnectionOperations} to provide
 * sessions, which are tracked via Micronaut's internal propagation mechanisms (rather than a manual
 * ThreadLocal).
 *
 * <p>Collection access takes part in a transaction only through its {@link Transaction} object. The
 * repository operations get it from {@link #findTransactionContext()}, which reads the transaction
 * status in the propagated context. So a repository call takes part in the transaction on every
 * thread that the context is propagated to.
 *
 * <h2>Important Design Note</h2>
 *
 * <p>This class and {@link NitriteConnectionOperations} must not use a ThreadLocal. A transaction
 * that is bound to a thread is missing on the other threads that work for it, and may stay behind
 * on a pooled thread.
 *
 * @since 5.2.0
 */
@Internal
public class DefaultNitriteTransactionOperations extends AbstractDefaultTransactionOperations<Session> implements NitriteTransactionOperations {

  private static final Logger LOG = LoggerFactory.getLogger(DefaultNitriteTransactionOperations.class);

  /**
   * Create a new Nitrite transaction operations instance.
   *
   * @param connectionOperations the connection operations
   * @param synchronousConnectionManager the synchronous connection manager
   */
  public DefaultNitriteTransactionOperations(
      final NitriteConnectionOperations connectionOperations,
      final SynchronousConnectionManager<Session> synchronousConnectionManager) {
    super(connectionOperations, synchronousConnectionManager);
    if (LOG.isTraceEnabled()) {
      LOG.trace("DefaultNitriteTransactionOperations initialized: {}", System.identityHashCode(this));
    }
  }

  @Override
  public Session getConnection() {
    return connectionOperations
        .findConnectionStatus()
        .map(ConnectionStatus::getConnection)
        .orElseThrow(() -> new NoTransactionException("No active Nitrite session"));
  }

  /**
   * Finds the transaction that repository calls take part in.
   *
   * <p>The innermost status decides. It has no transaction in a scope that runs without one, such
   * as {@code NOT_SUPPORTED}, and a context can outlive its transaction. Repository calls run
   * outside a transaction in both cases.
   *
   * @return the context of the active transaction, or null if there is none
   */
  @Nullable
  public NitriteTransactionContext findTransactionContext() {
    return findTransactionStatusInternal()
        .map(DefaultTransactionStatus::getTransaction)
        .filter(NitriteTransactionContext.class::isInstance)
        .map(NitriteTransactionContext.class::cast)
        .filter(context -> !context.isCompleted())
        .orElse(null);
  }

  @Override
  protected void doBegin(final DefaultTransactionStatus<Session> tx) {
    if (LOG.isTraceEnabled()) {
      LOG.trace(
          "DefaultNitriteTransactionOperations[{}] doBegin for {}",
          System.identityHashCode(this),
          System.identityHashCode(tx));
    }
    Session session = tx.getConnection();
    Transaction transaction = session.beginTransaction();
    NitriteTransactionContext context = new NitriteTransactionContext(transaction, tx.getTransactionDefinition().isReadOnly().orElse(false));
    tx.setTransaction(context);
  }

  @Override
  protected void doCommit(final DefaultTransactionStatus<Session> tx) {
    if (tx.getTransaction() instanceof NitriteTransactionContext context) {
      context.getTransaction().commit();
      context.setCompleted();
    }
  }

  @Override
  protected void doRollback(final DefaultTransactionStatus<Session> tx) {
    if (tx.getTransaction() instanceof NitriteTransactionContext context) {
      try {
        context.getTransaction().rollback();
      } finally {
        context.setCompleted();
      }
    }
  }

  @Override
  protected DefaultTransactionStatus<Session> createNewTransactionStatus(
      final ConnectionStatus<Session> connectionStatus, final TransactionDefinition definition) {
    return DefaultTransactionStatus.newTx(connectionStatus, definition, this);
  }

  @Override
  protected DefaultTransactionStatus<Session> createExistingTransactionStatus(
          final TransactionDefinition definition,
          final DefaultTransactionStatus<Session> existing) {
      DefaultTransactionStatus<Session> status = DefaultTransactionStatus.existingTx(existing.getConnectionStatus(), definition, existing, this);
      // Participating definitions can have a different read-only hint. Preserve the physical
      // context so suspension through a participating scope restores the original write policy.
      status.setTransaction(existing.getTransaction());
      return status;
  }

  @Override
  protected DefaultTransactionStatus<Session> createNoTxTransactionStatus(
      final ConnectionStatus<Session> connectionStatus, final TransactionDefinition definition) {
    return DefaultTransactionStatus.noTx(connectionStatus, definition, this);
  }
}
