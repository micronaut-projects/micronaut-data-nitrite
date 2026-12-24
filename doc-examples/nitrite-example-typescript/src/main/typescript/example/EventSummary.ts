import { Introspected } from "java:io.micronaut.core.annotation";
import { Status } from "./ExampleEvent";

// tag::dto-projection[]
@Introspected
export class EventSummary {
    constructor(readonly type: string, readonly status: Status, readonly score: number | null) {
    }
}
// end::dto-projection[]
