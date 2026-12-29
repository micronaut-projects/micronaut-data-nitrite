// tag::geometry-types[]
import { Coordinate, GeometryFactory, Point } from "java:org.locationtech.jts.geom";

export function createLocation(): Point {
    const factory = new GeometryFactory();

    // Create a Point - a single coordinate (x, y)
    // IMPORTANT: JTS uses (longitude, latitude), NOT (latitude, longitude)
    return factory.createPoint(new Coordinate(-74.0060, 40.7128)); // New York City
}
// end::geometry-types[]
