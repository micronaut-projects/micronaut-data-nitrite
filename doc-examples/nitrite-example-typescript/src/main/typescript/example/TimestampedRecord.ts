import { GeneratedValue, Id, MappedEntity } from "java:io.micronaut.data.annotation";

@MappedEntity
export class TimestampedRecord {
    @Id
    @GeneratedValue
    id: string | null = null;

    constructor(public name: string) {
    }
}
