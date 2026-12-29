import { GeneratedValue, Id, MappedEntity, Relation } from "java:io.micronaut.data.annotation";
import { UUID } from "java:java.util";
import { Widget } from "./Widget";

// tag::uuid-widget-order[]
@MappedEntity
export class WidgetOrder {
    @Id
    @GeneratedValue
    id: UUID | null = null;

    constructor(
        public orderNumber: string,
        @Relation(Relation.Kind.MANY_TO_ONE) public widget: Widget
    ) {
    }
}
// end::uuid-widget-order[]
