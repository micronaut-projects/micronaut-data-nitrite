import { Singleton } from "java:jakarta.inject";
import { TransactionDefinition } from "java:io.micronaut.transaction";
import { Transactional } from "java:io.micronaut.transaction.annotation";
import { Book } from "./Book";
import { BookRepository } from "./BookRepository";

/**
 * Demonstrates transactional usage for Nitrite repositories.
 */
@Singleton
export class TransactionService {
    constructor(private readonly bookRepository: BookRepository) {
    }

    // tag::transaction-managed[]
    @Transactional
    saveBook(title: string): void {
        this.bookRepository.persist(new Book(title));
    }
    // end::transaction-managed[]

    // tag::transaction-manual-rollback[]
    @Transactional
    saveAndRollback(title: string): void {
        this.bookRepository.persist(new Book(title));
        throw new Error("Not stored: " + title); // rolls back
    }
    // end::transaction-manual-rollback[]

    @Transactional({ propagation: TransactionDefinition.Propagation.NOT_SUPPORTED })
    logWithoutTransaction(title: string): void {
        this.bookRepository.persist(new Book(title));
    }
}
