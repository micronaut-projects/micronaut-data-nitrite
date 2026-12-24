import { GeneratedValue, Id, MappedEntity, Version } from "java:io.micronaut.data.annotation";
import { Instant } from "java:java.time";

// tag::versioned-book-temporal[]
@MappedEntity
export class VersionedBookTemporal {
    @Id
    @GeneratedValue
    id: string | null = null;

    @Version
    version: Instant | null = null; // <1>

    constructor(public title: string) {
    }
}
// end::versioned-book-temporal[]
