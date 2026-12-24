import { Instant } from "java:java.time";
import { Singleton } from "java:jakarta.inject";
import type { long } from "micronaut";
import { VersionedBook } from "./VersionedBook";
import { VersionedBookRepository } from "./VersionedBookRepository";
import { VersionedBookTemporalRepository } from "./VersionedBookTemporalRepository";

@Singleton
export class VersionedBookExample {
    constructor(
        private readonly bookRepository: VersionedBookRepository,
        private readonly temporalRepository: VersionedBookTemporalRepository
    ) {
    }

    // tag::optimistic-locking-usage[]
    async updateWithOptimisticLocking(id: string): Promise<void> {
        const book = (await this.bookRepository.findById(id)).orElse(null);
        if (book != null) {
            book.title = "Updated Title";
            await this.bookRepository.update(book); // Throws OptimisticLockException if version mismatch
        }
    }
    // end::optimistic-locking-usage[]

    // tag::save-versioned-new[]
    async saveNewVersionedBook(): Promise<VersionedBook> {
        const newBook = new VersionedBook("New Title");
        return this.bookRepository.save(newBook); // <1>
    }
    // end::save-versioned-new[]

    // tag::save-versioned-existing[]
    async saveExistingVersionedBook(id: string): Promise<void> {
        const book = (await this.bookRepository.findById(id)).orElse(null);
        if (book != null) {
            book.title = "Updated Title";
            const updated = await this.bookRepository.save(book); // <1>
        }
    }
    // end::save-versioned-existing[]

    // tag::partial-update-version[]
    partialUpdateWithVersion(id: string, currentVersion: long): void {
        // The version parameter must match the current version in the database
        this.bookRepository.updateTitle(id, "New Title", currentVersion);
    }
    // end::partial-update-version[]

    // tag::partial-delete-version[]
    partialDeleteWithVersion(id: string, currentVersion: long): void {
        // Delete with version check
        this.bookRepository.remove(id, currentVersion);
    }
    // end::partial-delete-version[]

    // tag::temporal-version-update[]
    temporalVersionUpdate(id: string, currentVersion: Instant): void {
        // The version parameter must match the current version in the database
        this.temporalRepository.updateTitle(id, "New Title", currentVersion);
    }
    // end::temporal-version-update[]
}
