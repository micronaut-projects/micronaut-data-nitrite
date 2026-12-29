import { GeneratedValue, Id, MappedEntity, Relation } from "java:io.micronaut.data.annotation";
import { Author } from "./Author";
import { Student } from "./Student";

// tag::book[]
@MappedEntity
export class Book {
    @Id
    @GeneratedValue
    id: string | null = null;

    // end::book[]
    // tag::book-many-to-one[]
    @Relation(Relation.Kind.MANY_TO_ONE)
    author: Author | null = null; // <1>
    // end::book-many-to-one[]

    // tag::book-many-to-many[]
    @Relation(Relation.Kind.MANY_TO_MANY)
    students: Student[] = []; // <1>
    // end::book-many-to-many[]

    // tag::book[]
    constructor(public title: string) {
    }
}
// end::book[]
