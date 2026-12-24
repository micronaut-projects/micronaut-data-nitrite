import { BeanContext } from "java:io.micronaut.context";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { AuditBookRepository } from "./AuditBookRepository";
import { Author } from "./Author";
import { AuthorRepository } from "./AuthorRepository";
import { AuthorRepositoryExample } from "./AuthorRepositoryExample";
import { Book } from "./Book";
import { authorNameEquals, BookRepository } from "./BookRepository";
import { BookRepositoryExample } from "./BookRepositoryExample";
import { StudentRepository } from "./StudentRepository";

@MicronautTest({ transactional: false })
export class BookRepositorySpec {
    @Inject context!: BeanContext;
    @Inject bookRepository!: BookRepository;
    @Inject auditBookRepository!: AuditBookRepository;
    @Inject authorRepository!: AuthorRepository;
    @Inject studentRepository!: StudentRepository;
    @Inject example!: BookRepositoryExample;
    @Inject authorExample!: AuthorRepositoryExample;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.bookRepository.deleteAll();
        await this.auditBookRepository.deleteAll();
        await this.authorRepository.deleteAll();
        await this.studentRepository.deleteAll();
    }

    @Test
    async testCrud(): Promise<void> {
        Assertions.assertEquals("The Stand Changed 0", await this.example.crud());
    }

    @Test
    async testNamedDatasource(): Promise<void> {
        await this.auditBookRepository.save(new Book("Audited"));
        Assertions.assertEquals(1, await this.auditBookRepository.count());
        Assertions.assertEquals(0, await this.bookRepository.count());
        Assertions.assertNotNull(this.example.namedDatasourceTransactions(this.context));
    }

    @Test
    async testCascadePersist(): Promise<void> {
        this.example.cascadePersist();

        const author = this.authorRepository.searchByName("Stephen King");
        Assertions.assertEquals("Pet Cemetery,The Stand", titles(author.books));
        Assertions.assertEquals("Pet Cemetery,The Stand", titles(this.authorRepository.queryById(author.id!)!.books));
        Assertions.assertEquals("Pet Cemetery,The Stand", titles(this.authorRepository.queryAll()[0].books));
        Assertions.assertEquals("Stephen King", this.authorRepository.findByBooksTitle("The Stand")!.name);

        Assertions.assertEquals("Pet Cemetery,The Stand", titles(this.bookRepository.findByAuthorName("Stephen King")));
        Assertions.assertEquals("Pet Cemetery,The Stand", titles(this.bookRepository.findAll(authorNameEquals("Stephen King"))));
        Assertions.assertEquals(2, this.bookRepository.countByAuthorId(author.id!));

        await this.authorExample.joinUsage(author.id!);
        this.authorExample.fetchOneToMany();
    }

    @Test
    async testManyToOne(): Promise<void> {
        const author = await this.authorRepository.save(new Author("Stephen King"));
        const book = new Book("The Stand");
        book.author = author;
        await this.bookRepository.save(book);

        Assertions.assertEquals("Stephen King", this.bookRepository.findByTitle("The Stand")!.author!.name);
    }

    @Test
    async testManyToMany(): Promise<void> {
        await this.example.manyToMany();
        this.example.fetchManyToMany();

        const books = this.bookRepository.queryAll();
        Assertions.assertEquals("Ivone", books.find(book => book.title === "The Roman Triumph")!.students.map(student => student.name).join());
        Assertions.assertEquals("Ivone,Peter", books.find(book => book.title === "Pompeii")!.students.map(student => student.name).sort().join());
        Assertions.assertEquals("Peter", this.studentRepository.findByName("Peter")!.name);
    }

    @Test
    async testQueries(): Promise<void> {
        await this.example.batchOperations();
        Assertions.assertEquals("Book 1,Book 2,Book 3", this.bookRepository.findDistinctTitle().sort().join());
        await this.bookRepository.save(new Book("Book 1"));

        Assertions.assertEquals("Book 1,Book 1", titles(this.bookRepository.findByTitleIgnoreCase("BOOK 1")));
        Assertions.assertEquals(4, this.bookRepository.findByTitleContainsIgnoreCase("ook").length);
        Assertions.assertEquals("Book 2,Book 3", titles(this.bookRepository.findByTitleIn(["Book 2", "Book 3"])));
        Assertions.assertEquals("Book 3", titles(this.bookRepository.findByTitleNotIn(["Book 1", "Book 2"])));
        Assertions.assertEquals(2, this.bookRepository.countByTitle("Book 1"));
    }
}

function titles(books: Iterable<Book>): string {
    return [...books].map(book => book.title).sort().join();
}
