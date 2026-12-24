import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { VersionedBook } from "./VersionedBook";
import { VersionedBookExample } from "./VersionedBookExample";
import { VersionedBookRepository } from "./VersionedBookRepository";
import { VersionedBookTemporal } from "./VersionedBookTemporal";
import { VersionedBookTemporalRepository } from "./VersionedBookTemporalRepository";

@MicronautTest({ transactional: false })
export class VersionedBookRepositorySpec {
    @Inject repository!: VersionedBookRepository;
    @Inject temporalRepository!: VersionedBookTemporalRepository;
    @Inject example!: VersionedBookExample;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.repository.deleteAll();
        await this.temporalRepository.deleteAll();
    }

    @Test
    async testVersionIsIncremented(): Promise<void> {
        const id = (await this.example.saveNewVersionedBook()).id!;
        Assertions.assertEquals("New Title 0", await this.stored(id));

        await this.example.updateWithOptimisticLocking(id);
        Assertions.assertEquals("Updated Title 1", await this.stored(id));

        await this.example.saveExistingVersionedBook(id);
        Assertions.assertEquals("Updated Title 2", await this.stored(id));

        this.example.partialUpdateWithVersion(id, 2);
        Assertions.assertEquals("New Title 3", await this.stored(id));

        this.example.partialDeleteWithVersion(id, 3);
        Assertions.assertFalse(await this.repository.existsById(id));
    }

    @Test
    async testStaleVersionIsRejected(): Promise<void> {
        const stale = await this.repository.save(new VersionedBook("Title"));
        await this.example.updateWithOptimisticLocking(stale.id!);

        let message = "";
        try {
            await this.repository.update(stale);
        } catch (e) {
            message = String(e);
        }
        Assertions.assertTrue(message.includes("OptimisticLockException"), message);
        Assertions.assertEquals("Updated Title 1", await this.stored(stale.id!));
    }

    @Test
    async testTemporalVersion(): Promise<void> {
        const book = await this.temporalRepository.save(new VersionedBookTemporal("Title"));
        const stored = (await this.temporalRepository.findById(book.id!)).orElseThrow();

        this.example.temporalVersionUpdate(book.id!, stored.version!);
        const updated = (await this.temporalRepository.findById(book.id!)).orElseThrow();
        Assertions.assertEquals("New Title", updated.title);

        this.temporalRepository.remove(book.id!, updated.version!);
        Assertions.assertFalse(await this.temporalRepository.existsById(book.id!));
    }

    private async stored(id: string): Promise<string> {
        const book = (await this.repository.findById(id)).orElseThrow();
        return `${book.title} ${book.version}`;
    }
}
