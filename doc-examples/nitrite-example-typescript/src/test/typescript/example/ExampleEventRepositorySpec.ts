import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { BigDecimal } from "java:java.math";
import { Instant, LocalDate, LocalDateTime } from "java:java.time";
import { Optional } from "java:java.util";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { EventAttempt, EventLocation, ExampleEvent, Status } from "./ExampleEvent";
import { ExampleEventRepository } from "./ExampleEventRepository";

@MicronautTest({ transactional: false })
export class ExampleEventRepositorySpec {
    @Inject repository!: ExampleEventRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.repository.deleteAll();
    }

    // tag::json-query-operators-usage[]
    @Test
    async testJsonQueryOperators(): Promise<void> {
        const first = event("created", "hello world", Status.ACTIVE, "10.00");
        first.priority = 1;
        first.tags = ["audit", "customer"];
        await this.repository.save(first);

        const second = event("updated", "", Status.INACTIVE, "20.00");
        second.priority = 2;
        second.tags = ["audit"];
        await this.repository.save(second);

        const third = event("deleted", null, Status.ACTIVE, "30.00");
        third.tags = ["system"];
        await this.repository.save(third);

        Assertions.assertNotNull(this.repository.findByTypeJson("created"));
        Assertions.assertEquals(2, this.repository.findByTypeNotEqualJson("created").length);
        Assertions.assertEquals(1, this.repository.findByPayloadRegex(".*world.*").length);
        Assertions.assertEquals(2, this.repository.findByPriorityExists(true).length);
        Assertions.assertEquals(2, this.repository.findByPriorityInJson([1, 2]).length);
        Assertions.assertEquals(1, this.repository.findByPriorityNotInJson([1, 2]).length);
        Assertions.assertEquals(1, this.repository.findByPayloadLike("%world%").length);
        Assertions.assertEquals(2, this.repository.findByPriorityNot(1).length);
        Assertions.assertEquals(2, this.repository.findByPayloadEmpty(true).length);
        Assertions.assertEquals(1, this.repository.findByTagsAll(["audit", "customer"]).length);
        const eventDate = LocalDate.of(2024, 1, 1);
        Assertions.assertEquals("created", this.repository.findByEventDateCamelCase(eventDate).map(found => found.type).join());
        Assertions.assertEquals("created", this.repository.findByEventDateSnakeCase(eventDate).map(found => found.type).join());
    }
    // end::json-query-operators-usage[]

    // tag::aggregation-usage[]
    @Test
    async testAggregations(): Promise<void> {
        await this.repository.save(event("created", "a", Status.ACTIVE, "10.00"));
        await this.repository.save(event("updated", "b", Status.ACTIVE, "30.00"));
        await this.repository.save(event("archived", "c", Status.INACTIVE, "100.00"));

        Assertions.assertEquals(30, this.repository.findMaxScoreByStatus(Status.ACTIVE));
        Assertions.assertEquals(10, this.repository.findMinScoreByStatus(Status.ACTIVE));
        Assertions.assertEquals(40, this.repository.findSumScoreByStatus(Status.ACTIVE));
        Assertions.assertEquals(20, this.repository.findAvgScoreByStatus(Status.ACTIVE));
        Assertions.assertEquals(LocalDate.of(2024, 1, 2), this.repository.findMaxEventDateByStatus(Status.ACTIVE));
        Assertions.assertEquals(LocalDate.of(2024, 1, 1), this.repository.findMinEventDateByStatus(Status.ACTIVE));
        Assertions.assertEquals(3, this.repository.countDistinctType());
    }
    // end::aggregation-usage[]

    // tag::json-project-usage[]
    @Test
    async testJsonProject(): Promise<void> {
        await this.repository.save(event("created", "a", Status.ACTIVE, "10.00"));
        await this.repository.save(event("updated", "b", Status.ACTIVE, "20.00"));
        await this.repository.save(event("archived", "c", Status.INACTIVE, "30.00"));

        const activeTypes = this.repository.findTypesByStatus(Status.ACTIVE);

        Assertions.assertEquals("created,updated", activeTypes.join());
    }
    // end::json-project-usage[]

    // tag::dto-projection-usage[]
    @Test
    async testDtoProjection(): Promise<void> {
        await this.repository.save(event("created", "a", Status.ACTIVE, "10.00"));
        await this.repository.save(event("updated", "b", Status.ACTIVE, "20.00"));
        await this.repository.save(event("archived", "c", Status.INACTIVE, "30.00"));

        const summaries = this.repository.findByStatus(Status.ACTIVE);

        Assertions.assertEquals("created,updated", summaries.map(summary => summary.type).join());
    }
    // end::dto-projection-usage[]

    // tag::type-mapping-usage[]
    @Test
    async testTypeMappingRoundTrip(): Promise<void> {
        const occurredAt = Instant.parse("2024-01-01T10:15:30Z");
        const eventDateTime = LocalDateTime.of(2024, 1, 1, 10, 15, 30);
        const typed = event("typed", "payload", Status.PENDING, "123.45");
        typed.eventDate = LocalDate.of(2024, 1, 1);
        typed.occurredAt = occurredAt;
        typed.eventDateTime = eventDateTime;
        typed.data = new Uint8Array([1, 2, 3]);
        typed.metadata = new Map([["source", "docs"], ["tenant", "primary"]]);
        typed.attempts = new Map([
            ["first", new EventAttempt("worker-a", 1)],
            ["second", new EventAttempt("worker-b", 2)]
        ]);
        typed.note = Optional.of("optional note");
        typed.location = new EventLocation("eu-west", "zone-a");

        const saved = await this.repository.save(typed);
        const reloaded = (await this.repository.findById(saved.id!)).orElseThrow();

        Assertions.assertEquals(Status.PENDING, reloaded.status); // <1>
        Assertions.assertEquals(LocalDate.of(2024, 1, 1), reloaded.eventDate); // <2>
        Assertions.assertEquals(eventDateTime, reloaded.eventDateTime); // <2>
        Assertions.assertEquals(occurredAt, reloaded.occurredAt); // <2>
        Assertions.assertEquals(new BigDecimal("123.45"), reloaded.amount); // <3>
        Assertions.assertArrayEquals(new Uint8Array([1, 2, 3]), reloaded.data); // <4>
        Assertions.assertEquals("docs", reloaded.metadata!.get("source")); // <5>
        Assertions.assertEquals("worker-a", reloaded.attempts!.get("first")!.handler); // <5>
        Assertions.assertEquals(2, reloaded.attempts!.get("second")!.retries); // <5>
        Assertions.assertEquals("optional note", reloaded.note!.orElseThrow()); // <6>
        Assertions.assertEquals("eu-west", reloaded.location!.region); // <7>
    }
    // end::type-mapping-usage[]
}

const EVENT_DAYS = new Map([["created", 1], ["updated", 2]]);

function event(type: string, payload: string | null, status: Status, amount: string): ExampleEvent {
    const created = new ExampleEvent(type, payload, status, new BigDecimal(amount));
    created.score = Number(amount);
    created.eventDate = LocalDate.of(2024, 1, EVENT_DAYS.get(type) ?? 3);
    return created;
}
