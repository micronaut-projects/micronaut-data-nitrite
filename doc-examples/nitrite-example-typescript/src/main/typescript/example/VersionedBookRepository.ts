import { Id, Version } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { provided } from "micronaut";
import type { long } from "micronaut";
import { VersionedBook } from "./VersionedBook";

// tag::versioned-repository-declaration[]
export interface VersionedBookRepository extends CrudRepository<VersionedBook, string> {
}

@NitriteRepository
export abstract class VersionedBookRepository {
// end::versioned-repository-declaration[]

    // tag::versioned-repository[]
    // Partial update with version check
    updateTitle(@Id id: string, title: string, @Version version: long): void {
        return provided();
    }

    // Partial delete with version check
    remove(@Id id: string, @Version version: long): void {
        return provided();
    }
    // end::versioned-repository[]
// tag::versioned-repository-declaration[]
}
// end::versioned-repository-declaration[]
