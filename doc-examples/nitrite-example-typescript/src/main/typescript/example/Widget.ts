import { GeneratedValue, Id, MappedEntity } from "java:io.micronaut.data.annotation";
import { UUID } from "java:java.util";

// tag::uuid-widget[]
@MappedEntity("widgets")
export class Widget {
    @Id
    @GeneratedValue
    id: UUID | null = null;

    constructor(public name: string) {
    }
}
// end::uuid-widget[]
