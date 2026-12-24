import { GeneratedValue, Id, MappedEntity } from "java:io.micronaut.data.annotation";
import type { long } from "micronaut";

// tag::composite-fk-parent[]
@MappedEntity
export class CompositeFkParent {
    @Id
    @GeneratedValue
    id: string | null = null;

    constructor(public tenantId: string, public refId: long) {
    }
}
// end::composite-fk-parent[]
