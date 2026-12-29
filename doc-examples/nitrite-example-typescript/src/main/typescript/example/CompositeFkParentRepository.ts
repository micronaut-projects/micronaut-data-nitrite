import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { CompositeFkParent } from "./CompositeFkParent";

export interface CompositeFkParentRepository extends CrudRepository<CompositeFkParent, string> {
}

@NitriteRepository
export abstract class CompositeFkParentRepository {
}
