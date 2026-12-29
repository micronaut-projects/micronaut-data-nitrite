import { EntityEventContext, EntityEventListener } from "java:io.micronaut.data.event";
import { Singleton } from "java:jakarta.inject";
import { TimestampedRecord } from "./TimestampedRecord";

// tag::pre-persist-listener[]
@Singleton
export class VetoTimestampedRecordListener implements EntityEventListener.Required<TimestampedRecord> {
    prePersist(context: EntityEventContext<TimestampedRecord>): boolean {
        return context.getEntity().name !== "veto-me";
    }
}
// end::pre-persist-listener[]
