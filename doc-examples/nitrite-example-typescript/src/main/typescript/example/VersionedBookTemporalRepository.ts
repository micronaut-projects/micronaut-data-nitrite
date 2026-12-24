import { Id, Version } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { Instant } from "java:java.time";
import { provided } from "micronaut";
import { VersionedBookTemporal } from "./VersionedBookTemporal";

// tag::versioned-temporal-repository[]
export interface VersionedBookTemporalRepository extends CrudRepository<VersionedBookTemporal, string> {
}

@NitriteRepository
export abstract class VersionedBookTemporalRepository {
    // Partial update with version check
    updateTitle(@Id id: string, title: string, @Version version: Instant): void {
        return provided();
    }

    // Partial delete with version check
    remove(@Id id: string, @Version version: Instant): void {
        return provided();
    }
}
// end::versioned-temporal-repository[]
