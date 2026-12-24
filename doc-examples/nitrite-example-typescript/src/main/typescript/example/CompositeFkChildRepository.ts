import { Join } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { provided } from "micronaut";
import { CompositeFkChild } from "./CompositeFkChild";

// tag::composite-fk-repository[]
export interface CompositeFkChildRepository extends CrudRepository<CompositeFkChild, string> {
}

@NitriteRepository
export abstract class CompositeFkChildRepository {
    @Join("parent")
    findByName(name: string): CompositeFkChild | null {
        return provided();
    }
}
// end::composite-fk-repository[]
