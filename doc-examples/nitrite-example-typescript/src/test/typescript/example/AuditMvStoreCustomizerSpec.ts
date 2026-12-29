import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Named } from "java:jakarta.inject";
import { Nitrite } from "java:org.dizitart.no2";
import { MVStoreConfig } from "java:org.dizitart.no2.mvstore";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { AuditBookRepository } from "./AuditBookRepository";
import { Book } from "./Book";

// The customizer runs only for a store on disk
@MicronautTest({ transactional: false })
@Property({ name: "micronaut.nitrite.audit.storage-mode", value: "MVSTORE" })
@Property({ name: "micronaut.nitrite.audit.db-path", value: "build/audit.db" })
export class AuditMvStoreCustomizerSpec {
    @Inject auditBookRepository!: AuditBookRepository;
    @Inject @Named("audit") nitrite!: Nitrite;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.auditBookRepository.deleteAll();
    }

    @Test
    async testCustomizedStore(): Promise<void> {
        await this.auditBookRepository.save(new Book("Audited"));
        Assertions.assertEquals(1, await this.auditBookRepository.count());

        const config = this.nitrite.getStore().getStoreConfig();
        Assertions.assertTrue(config instanceof MVStoreConfig);
        if (config instanceof MVStoreConfig) {
            Assertions.assertEquals(4096, config.autoCommitBufferSize()); // the default is 1024
        }
    }
}
