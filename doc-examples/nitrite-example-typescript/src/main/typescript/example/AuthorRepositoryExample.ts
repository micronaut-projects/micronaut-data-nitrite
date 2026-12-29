import { Inject, Singleton } from "java:jakarta.inject";
import { AuthorRepository } from "./AuthorRepository";

@Singleton
export class AuthorRepositoryExample {
    @Inject authorRepository!: AuthorRepository;

    // tag::join-usage[]
    async joinUsage(id: string): Promise<void> {
        // Books will be empty (lazy loading)
        const author = (await this.authorRepository.findById(id)).orElse(null);

        // Books will be populated (eager loading via repository method with @Join)
        const authorWithBooks = this.authorRepository.searchByName("Stephen King");
    }
    // end::join-usage[]

    // tag::join-fetch[]
    fetchOneToMany(): void {
        // queryAll() has @Join("books") so each author's books are eagerly loaded
        for (const author of this.authorRepository.queryAll()) {
            for (const book of author.books) {
                // Access book properties
            }
        }
    }
    // end::join-fetch[]
}
