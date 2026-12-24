import { Embeddable, GeneratedValue, Id, MappedEntity } from "java:io.micronaut.data.annotation";
import { Serdeable } from "java:io.micronaut.serde.annotation";
import { BigDecimal } from "java:java.math";
import { Instant, LocalDate, LocalDateTime } from "java:java.time";
import type { bytes, int, JavaOptional } from "micronaut";

@Embeddable
export class EventLocation {
    constructor(public region: string, public zone: string) {
    }
}

@Serdeable
export class EventAttempt {
    constructor(public handler: string, public retries: int) {
    }
}

// tag::event-type-mapping[]
export enum Status {
    ACTIVE = "ACTIVE",
    INACTIVE = "INACTIVE",
    PENDING = "PENDING"
}

@MappedEntity
export class ExampleEvent {
    // end::event-type-mapping[]
    @Id
    @GeneratedValue
    id: string | null = null;
    priority: int | null = null;
    score: number | null = null;

    // tag::event-type-mapping[]
    status: Status; // <1>
    eventDate: LocalDate | null = null; // <2>
    eventDateTime: LocalDateTime | null = null; // <2>
    occurredAt: Instant | null = null; // <2>
    amount: BigDecimal; // <3>
    data: bytes | null = null; // <4>
    tags: string[] | null = null; // <5>
    metadata: Map<string, string> | null = null; // <6>
    attempts: Map<string, EventAttempt> | null = null; // <6>
    note: JavaOptional<string> | null = null; // <7>
    location: EventLocation | null = null; // <8>
    // end::event-type-mapping[]

    constructor(public type: string, public payload: string | null, status: Status, amount: BigDecimal) {
        this.status = status;
        this.amount = amount;
    }
// tag::event-type-mapping[]
}
// end::event-type-mapping[]
