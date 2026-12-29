import { Query } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { LocalDate } from "java:java.time";
import { provided } from "micronaut";
import type { int, long } from "micronaut";
import { EventSummary } from "./EventSummary";
import { ExampleEvent, Status } from "./ExampleEvent";

// tag::json-query-operators[]
// tag::json-project[]
// tag::dto-projection-repository[]
// tag::aggregations[]
export interface ExampleEventRepository extends CrudRepository<ExampleEvent, string> {
}

@NitriteRepository
export abstract class ExampleEventRepository {
// end::json-query-operators[]
// end::json-project[]
// end::dto-projection-repository[]
// end::aggregations[]

    // tag::json-query-operators[]
    @Query(`{"type": {"$eq": :type}}`)
    findByTypeJson(type: string): ExampleEvent | null {
        return provided();
    }

    @Query(`{"type": {"$ne": :type}}`)
    findByTypeNotEqualJson(type: string): ExampleEvent[] {
        return provided();
    }

    @Query(`{"payload": {"$regex": :pattern}}`)
    findByPayloadRegex(pattern: string): ExampleEvent[] {
        return provided();
    }

    @Query(`{"priority": {"$exists": :exists}}`)
    findByPriorityExists(exists: boolean): ExampleEvent[] {
        return provided();
    }

    @Query(`{"priority": {"$in": :priorities}}`)
    findByPriorityInJson(priorities: int[]): ExampleEvent[] {
        return provided();
    }

    @Query(`{"priority": {"$nin": :priorities}}`)
    findByPriorityNotInJson(priorities: int[]): ExampleEvent[] {
        return provided();
    }

    @Query(`{"payload": {"$like": :pattern}}`)
    findByPayloadLike(pattern: string): ExampleEvent[] {
        return provided();
    }

    @Query(`{"priority": {"$not": {"$eq": :priority}}}`)
    findByPriorityNot(priority: int): ExampleEvent[] {
        return provided();
    }

    @Query(`{"payload": {"$empty": :empty}}`)
    findByPayloadEmpty(empty: boolean): ExampleEvent[] {
        return provided();
    }

    @Query(`{"tags": {"$all": :tags}}`)
    findByTagsAll(tags: string[]): ExampleEvent[] {
        return provided();
    }
    // end::json-query-operators[]

    // tag::json-field-names[]
    @Query(`{"eventDate": {"$eq": :eventDate}}`)
    findByEventDateCamelCase(eventDate: LocalDate): ExampleEvent[] {
        return provided();
    }

    @Query(`{"event_date": {"$eq": :eventDate}}`)
    findByEventDateSnakeCase(eventDate: LocalDate): ExampleEvent[] {
        return provided();
    }
    // end::json-field-names[]

    // tag::json-project[]
    @Query(`{"$project": "type", "status": {"$eq": :status}}`)
    findTypesByStatus(status: Status): string[] {
        return provided();
    }
    // end::json-project[]

    // tag::dto-projection-repository[]
    abstract findByStatus(status: Status): EventSummary[];
    // end::dto-projection-repository[]

    // tag::aggregations[]
    abstract findMaxScoreByStatus(status: Status): number | null;

    abstract findMinScoreByStatus(status: Status): number | null;

    abstract findSumScoreByStatus(status: Status): number | null;

    abstract findAvgScoreByStatus(status: Status): number | null;

    abstract findMaxEventDateByStatus(status: Status): LocalDate | null;

    abstract findMinEventDateByStatus(status: Status): LocalDate | null;

    abstract countDistinctType(): long;
    // end::aggregations[]
// tag::json-query-operators[]
// tag::json-project[]
// tag::dto-projection-repository[]
// tag::aggregations[]
}
// end::json-query-operators[]
// end::json-project[]
// end::dto-projection-repository[]
// end::aggregations[]
