import { GeneratedValue, Id, MappedEntity } from "java:io.micronaut.data.annotation";
import { LocalDate } from "java:java.time";

// tag::personWithDateOfBirth[]
@MappedEntity
export class PersonWithDateOfBirth {
    @Id
    @GeneratedValue
    id: string | null = null;

    constructor(public name: string, public dateOfBirth: LocalDate) {
    }
}
// end::personWithDateOfBirth[]
