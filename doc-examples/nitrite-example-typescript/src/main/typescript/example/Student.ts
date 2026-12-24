import { GeneratedValue, Id, MappedEntity, Relation } from "java:io.micronaut.data.annotation";
import { Book } from "./Book";

// tag::student[]
@MappedEntity
export class Student {
    @Id
    @GeneratedValue
    id: string | null = null;

    @Relation({ value: Relation.Kind.MANY_TO_MANY, mappedBy: "students" })
    books: Book[] = []; // <1>

    constructor(public name: string) {
    }
}
// end::student[]
