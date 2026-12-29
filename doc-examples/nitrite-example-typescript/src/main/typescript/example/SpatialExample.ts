import { Singleton } from "java:jakarta.inject";
import { Coordinate, GeometryFactory } from "java:org.locationtech.jts.geom";
import { IndexedBook } from "./IndexedBook";
import { IndexedBookRepository } from "./IndexedBookRepository";

// tag::near-usage[]
@Singleton
export class SpatialExample {
    constructor(private readonly repository: IndexedBookRepository) {
    }

    findNearMaine(): IndexedBook[] {
        const factory = new GeometryFactory();

        // Create a point for Maine, USA (longitude, latitude order!)
        // IMPORTANT: JTS uses (x, y) = (longitude, latitude), NOT (latitude, longitude)
        const maine = factory.createPoint(new Coordinate(-69.0, 45.0));

        // Find books within 100km of Maine
        return this.repository.findByLocationNear(maine, 100000);
    }
}
// end::near-usage[]

// tag::within-usage[]
@Singleton
export class WithinExample {
    constructor(private readonly repository: IndexedBookRepository) {
    }

    findInMaine(): IndexedBook[] {
        const factory = new GeometryFactory();

        // Create a bounding box (polygon) around Maine
        // Coordinates must be in (longitude, latitude) order
        const maineBox = factory.createPolygon([
            new Coordinate(-71.0, 43.0), // Southwest corner
            new Coordinate(-67.0, 43.0), // Southeast corner
            new Coordinate(-67.0, 47.0), // Northeast corner
            new Coordinate(-71.0, 47.0), // Northwest corner
            new Coordinate(-71.0, 43.0)  // Close the ring
        ]);

        // Find books within the bounding box
        return this.repository.findByLocationWithin(maineBox);
    }
}
// end::within-usage[]

// tag::intersects-usage[]
@Singleton
export class IntersectsExample {
    constructor(private readonly repository: IndexedBookRepository) {
    }

    findOnLine(): IndexedBook[] {
        const factory = new GeometryFactory();

        // Create a line that crosses Maine
        // Coordinates must be in (longitude, latitude) order
        const line = factory.createLineString([
            new Coordinate(-70.0, 44.0),
            new Coordinate(-68.0, 46.0)
        ]);

        // Find books whose location intersects the line
        return this.repository.findByLocationIntersects(line);
    }
}
// end::intersects-usage[]
