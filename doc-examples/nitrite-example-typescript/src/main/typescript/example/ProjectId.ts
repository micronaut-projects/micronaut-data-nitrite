import { Embeddable } from "java:io.micronaut.data.annotation";
import type { int } from "micronaut";

// tag::projectId[]
@Embeddable
export class ProjectId {
    constructor(readonly departmentId: int, readonly projectNumber: int) {
    }
}
// end::projectId[]
