import { Query } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { UUID } from "java:java.util";
import { provided } from "micronaut";
import { WidgetOrder } from "./WidgetOrder";

// tag::uuid-widget-order-repository[]
export interface WidgetOrderRepository extends CrudRepository<WidgetOrder, UUID> {
}

@NitriteRepository
export abstract class WidgetOrderRepository {
    @Query(`{"widget": {"$eq": :value}}`)
    findByWidgetValue(value: string): WidgetOrder[] {
        return provided();
    }
}
// end::uuid-widget-order-repository[]
