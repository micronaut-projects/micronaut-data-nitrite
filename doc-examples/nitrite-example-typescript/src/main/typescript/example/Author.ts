import { GeneratedValue, Id, MappedEntity, Relation } from "java:io.micronaut.data.annotation";
import { Book } from "./Book";

// tag::author[]
@MappedEntity
export class Author {
    @Id
    @GeneratedValue
    id: string | null = null;

    @Relation({ value: Relation.Kind.ONE_TO_MANY, mappedBy: "author", cascade: Relation.Cascade.PERSIST })
    books: Book[] = []; // <1>

    constructor(public name: string) {
    }
}
// end::author[]
