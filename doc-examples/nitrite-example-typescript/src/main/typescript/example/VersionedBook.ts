import { GeneratedValue, Id, MappedEntity, Version } from "java:io.micronaut.data.annotation";
import type { long } from "micronaut";

// tag::versioned-book[]
@MappedEntity
export class VersionedBook {
    @Id
    @GeneratedValue
    id: string | null = null;

    @Version
    version: long | null = null; // <1>

    constructor(public title: string) {
    }
}
// end::versioned-book[]
