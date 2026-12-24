import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { TimestampedRecord } from "./TimestampedRecord";

export interface TimestampedRecordRepository extends CrudRepository<TimestampedRecord, string> {
}

@NitriteRepository
export abstract class TimestampedRecordRepository {
}
