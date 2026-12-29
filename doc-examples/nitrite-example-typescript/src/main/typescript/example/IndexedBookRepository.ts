import { Query } from "java:io.micronaut.data.annotation";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { Geometry, LineString, Polygon } from "java:org.locationtech.jts.geom";
import { provided } from "micronaut";
import { IndexedBook } from "./IndexedBook";

export interface IndexedBookRepository extends CrudRepository<IndexedBook, string> {
}

@NitriteRepository
export abstract class IndexedBookRepository {
    // tag::text-query[]
    @Query(`{"description": {"$text": :text}}`)
    searchByDescription(text: string): IndexedBook[] {
        return provided();
    }
    // end::text-query[]

    // tag::near-query[]
    @Query(`{"location": {"$near": {"center": :location, "distance": :maxDistance}}}`)
    findByLocationNearQuery(location: Geometry, maxDistance: number): IndexedBook[] {
        return provided();
    }
    // end::near-query[]

    // tag::derived-spatial[]
    abstract findByLocationNear(location: Geometry, maxDistance: number): IndexedBook[];

    // end::derived-spatial[]
    // tag::within-query[]
    @Query(`{"location": {"$within": :area}}`)
    findByLocationWithin(area: Polygon): IndexedBook[] {
        return provided();
    }
    // end::within-query[]

    // tag::derived-spatial[]
    abstract findByLocationGeoWithin(area: Geometry): IndexedBook[];

    // end::derived-spatial[]
    // tag::intersects-query[]
    @Query(`{"location": {"$intersects": :geometry}}`)
    findByLocationIntersects(geometry: LineString): IndexedBook[] {
        return provided();
    }
    // end::intersects-query[]

    // tag::derived-spatial[]
    abstract findByLocationGeoIntersects(geometry: Geometry): IndexedBook[];
    // end::derived-spatial[]
}
