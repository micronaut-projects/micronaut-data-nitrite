import { BeanContext } from "java:io.micronaut.context";
import { NitriteTransactionOperations } from "java:io.micronaut.data.nitrite.transaction";
import { Qualifiers } from "java:io.micronaut.inject.qualifiers";
import { Inject, Singleton } from "java:jakarta.inject";
import { Author } from "./Author";
import { AuthorRepository } from "./AuthorRepository";
import { Book } from "./Book";
import { BookRepository } from "./BookRepository";
import { Student } from "./Student";
import { StudentRepository } from "./StudentRepository";

@Singleton
export class BookRepositoryExample {
    // tag::inject[]
    @Inject bookRepository!: BookRepository;
    @Inject studentRepository!: StudentRepository;
    // end::inject[]
    @Inject authorRepository!: AuthorRepository;

    namedDatasourceTransactions(beanContext: BeanContext): NitriteTransactionOperations {
        // tag::named-datasource-transactions[]
        const auditTransactions =
            beanContext.getBean(NitriteTransactionOperations, Qualifiers.byName("audit"));
        // end::named-datasource-transactions[]
        return auditTransactions;
    }

    async crud(): Promise<string> {
        // tag::save[]
        const book = await this.bookRepository.save(new Book("The Stand"));
        // end::save[]
        const id = book.id!;

        // tag::read[]
        const found = (await this.bookRepository.findById(id)).orElseThrow();
        // end::read[]

        // tag::update[]
        this.bookRepository.updateTitle(id, "Changed");
        // end::update[]
        const changed = (await this.bookRepository.findById(id)).orElseThrow();

        // tag::delete[]
        await this.bookRepository.deleteById(id);
        // end::delete[]
        return `${found.title} ${changed.title} ${await this.bookRepository.count()}`;
    }

    // tag::cascade-persist[]
    cascadePersist(): void {
        const author = new Author("Stephen King");
        author.books = [
            new Book("The Stand"),
            new Book("Pet Cemetery")
        ];

        // With Cascade.PERSIST, saving the author also saves the books
        this.authorRepository.persist(author);
    }
    // end::cascade-persist[]

    // tag::manyToMany[]
    async manyToMany(): Promise<void> {
        // Create students
        const [peter, ivone] = await this.studentRepository.saveAll([new Student("Peter"), new Student("Ivone")]);

        // Create books with students (MANY_TO_MANY)
        const triumph = new Book("The Roman Triumph");
        triumph.students = [ivone];
        const pompeii = new Book("Pompeii");
        pompeii.students = [peter, ivone];
        await this.bookRepository.saveAll([triumph, pompeii]);
    }
    // end::manyToMany[]

    // tag::many-to-many-fetch[]
    fetchManyToMany(): void {
        const books = this.bookRepository.queryAll(); // <1>
        for (const book of books) {
            const students = book.students; // <2>
        }
    }
    // end::many-to-many-fetch[]

    // tag::batch-operations[]
    async batchOperations(): Promise<void> {
        const books = [
            new Book("Book 1"),
            new Book("Book 2"),
            new Book("Book 3")
        ];
        await this.bookRepository.saveAll(books); // Single batch operation
    }
    // end::batch-operations[]
}
