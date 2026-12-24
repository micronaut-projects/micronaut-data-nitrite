import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { BookRepository } from "./BookRepository";
import { TransactionService } from "./TransactionService";

@MicronautTest({ transactional: false })
export class TransactionServiceSpec {
    @Inject transactionService!: TransactionService;
    @Inject bookRepository!: BookRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.bookRepository.deleteAll();
    }

    @Test
    testTransactionalSave(): void {
        this.transactionService.saveBook("Transactional Book");
        Assertions.assertNotNull(this.bookRepository.findByTitle("Transactional Book"));
    }

    @Test
    testRollback(): void {
        let message = "";
        try {
            this.transactionService.saveAndRollback("Rolled back");
        } catch (e) {
            message = String(e);
        }
        Assertions.assertTrue(message.includes("Not stored: Rolled back"), message);
        Assertions.assertNull(this.bookRepository.findByTitle("Rolled back"));
    }

    @Test
    testNonTransactionalOperation(): void {
        this.transactionService.logWithoutTransaction("Non-transactional Book");
        Assertions.assertNotNull(this.bookRepository.findByTitle("Non-transactional Book"));
    }
}
