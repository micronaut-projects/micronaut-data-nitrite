import { GeneratedValue, Id, Index, MappedEntity } from "java:io.micronaut.data.annotation";
import { FullTextIndex, SpatialIndex } from "java:io.micronaut.data.nitrite.annotation";
import { Geometry } from "java:org.locationtech.jts.geom";
import type { int } from "micronaut";

// tag::compound-index[]
@MappedEntity
@Index({ name: "book_title_pages", columns: ["title", "pages"] })
export class IndexedBook {
// end::compound-index[]

    @Id
    @GeneratedValue
    id: string | null = null;

    // tag::property-index[]
    @Index({ columns: "title" })
    title: string;
    // end::property-index[]

    pages: int;

    @FullTextIndex
    description: string | null = null;

    // tag::spatial-index[]
    @SpatialIndex
    location: Geometry | null = null;
    // end::spatial-index[]

    constructor(title: string, pages: int) {
        this.title = title;
        this.pages = pages;
    }
}
