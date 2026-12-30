package example

import org.locationtech.jts.geom.{Coordinate, GeometryFactory, Point}

// tag::geometry-types[]
object GeometryTypesExample:

  def main(args: Array[String]): Unit =
    val factory = GeometryFactory()

    // Create a Point - a single coordinate (x, y)
    // IMPORTANT: JTS uses (longitude, latitude), NOT (latitude, longitude)
    val nyc: Point = factory.createPoint(Coordinate(-74.0060, 40.7128))

    // Use the geometry in your entity
    // entity.location = nyc
// end::geometry-types[]
