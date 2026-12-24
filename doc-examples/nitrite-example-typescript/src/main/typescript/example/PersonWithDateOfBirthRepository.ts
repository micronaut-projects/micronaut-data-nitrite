import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import type { long } from "micronaut";
import { PersonWithDateOfBirth } from "./PersonWithDateOfBirth";

// tag::personWithDateOfBirthRepository[]
export interface PersonWithDateOfBirthRepository extends CrudRepository<PersonWithDateOfBirth, string> {
}

@NitriteRepository
export abstract class PersonWithDateOfBirthRepository {
    // tag::personWithDateOfBirthRepository-countByName[]
    abstract countByName(name: string): long;
    // end::personWithDateOfBirthRepository-countByName[]
}
// end::personWithDateOfBirthRepository[]
