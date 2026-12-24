import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { Book } from "./Book";

// tag::named-datasource-repository[]
export interface AuditBookRepository extends CrudRepository<Book, string> {
}

@NitriteRepository("audit")
export abstract class AuditBookRepository {
}
// end::named-datasource-repository[]
