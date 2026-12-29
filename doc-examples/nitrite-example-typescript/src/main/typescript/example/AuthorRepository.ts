import { Join } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { provided } from "micronaut";
import { Author } from "./Author";

// tag::join-example[]
export interface AuthorRepository extends CrudRepository<Author, string> {
}

@NitriteRepository
export abstract class AuthorRepository {
    // end::join-example[]
    // tag::persist[]
    // Returns nothing: the saved books refer back to the author
    abstract persist(author: Author): void;
    // end::persist[]

    // tag::join-example[]
    // Fetch books when finding by ID
    @Join("books")
    queryById(id: string): Author | null {
        return provided();
    }

    // Fetch books when searching by name
    @Join("books")
    searchByName(name: string): Author {
        return provided();
    }

    // Fetch all authors with their books eagerly loaded
    @Join("books")
    queryAll(): Author[] {
        return provided();
    }

    // tag::reverse-lookup[]
    // Find authors by their book's title (reverse lookup on ONE_TO_MANY)
    abstract findByBooksTitle(title: string): Author | null;
    // end::reverse-lookup[]
}
// end::join-example[]
