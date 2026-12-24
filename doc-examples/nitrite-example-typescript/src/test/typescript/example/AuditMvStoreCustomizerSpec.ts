import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { AuditBookRepository } from "./AuditBookRepository";
import { Book } from "./Book";

// The customizer runs only for a store on disk
@MicronautTest({ transactional: false })
@Property({ name: "micronaut.nitrite.audit.storage-mode", value: "MVSTORE" })
@Property({ name: "micronaut.nitrite.audit.db-path", value: "build/audit.db" })
export class AuditMvStoreCustomizerSpec {
    @Inject auditBookRepository!: AuditBookRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.auditBookRepository.deleteAll();
    }

    @Test
    async testCustomizedStore(): Promise<void> {
        await this.auditBookRepository.save(new Book("Audited"));
        Assertions.assertEquals(1, await this.auditBookRepository.count());
    }
}
