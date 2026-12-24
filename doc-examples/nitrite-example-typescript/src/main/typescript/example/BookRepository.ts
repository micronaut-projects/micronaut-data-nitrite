import { Id, Join } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { JpaSpecificationExecutor } from "java:io.micronaut.data.repository.jpa";
import { PredicateSpecification } from "java:io.micronaut.data.repository.jpa.criteria";
import { provided } from "micronaut";
import type { long } from "micronaut";
import { Book } from "./Book";

// tag::repository[]
type BookQueries = CrudRepository<Book, string> & JpaSpecificationExecutor<Book>;

export interface BookRepository extends BookQueries {
}

@NitriteRepository
export abstract class BookRepository {
// end::repository[]

    abstract persist(book: Book): Book;

    abstract findByTitle(title: string): Book | null;

    // tag::join-students[]
    // Eagerly fetch students for all books (MANY_TO_MANY)
    @Join("students")
    queryAll(): Book[] {
        return provided();
    }
    // end::join-students[]

    // tag::update[]
    updateTitle(@Id id: string, title: string): void {
        return provided();
    }
    // end::update[]

    // tag::findByAuthorName[]
    abstract findByAuthorName(authorName: string): Book[];
    // end::findByAuthorName[]

    // tag::case-insensitive[]
    // Case-insensitive search by title
    abstract findByTitleIgnoreCase(title: string): Book[];

    // Case-insensitive contains
    abstract findByTitleContainsIgnoreCase(keyword: string): Book[];
    // end::case-insensitive[]

    // tag::in-queries[]
    // IN query
    abstract findByTitleIn(titles: string[]): Book[];

    // NOT IN query
    abstract findByTitleNotIn(titles: string[]): Book[];
    // end::in-queries[]

    // tag::projections[]
    // Single-field projection - returns string[]
    abstract findDistinctTitle(): string[];

    // Count query - returns long
    abstract countByAuthorId(authorId: string): long;

    // Aggregate functions
    abstract countByTitle(title: string): long;
    // end::projections[]
// tag::repository[]
}
// end::repository[]

// tag::association-navigation[]
export function authorNameEquals(name: string): PredicateSpecification<Book> {
    return PredicateSpecification.where<Book>((root, criteriaBuilder) =>
        criteriaBuilder.equal(root.get("author").get("name"), name));
}
// end::association-navigation[]
