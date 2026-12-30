package example

import io.micronaut.context.ApplicationContext
import org.locationtech.jts.geom.{Coordinate, GeometryFactory}

// tag::near-usage[]
object SpatialExample:

  def main(args: Array[String]): Unit =
    scala.util.Using.resource(ApplicationContext.run()) { ctx =>
      val repository = ctx.getBean(classOf[IndexedBookRepository])
      val factory = GeometryFactory()

      // Create a point for Maine, USA (longitude, latitude order!)
      // IMPORTANT: JTS uses (x, y) = (longitude, latitude), NOT (latitude, longitude)
      val maine = factory.createPoint(Coordinate(-69.0, 45.0))

      // Find books within 100km of Maine
      val nearResults = repository.findByLocationNear(maine, 100000)

      println(s"Near results: ${nearResults.size}")
    }
// end::near-usage[]

// tag::within-usage[]
object WithinExample:

  def main(args: Array[String]): Unit =
    scala.util.Using.resource(ApplicationContext.run()) { ctx =>
      val repository = ctx.getBean(classOf[IndexedBookRepository])
      val factory = GeometryFactory()

      // Create a bounding box (polygon) around Maine
      // Coordinates must be in (longitude, latitude) order
      val maineBox = factory.createPolygon(Array(
        Coordinate(-71.0, 43.0), // Southwest corner
        Coordinate(-67.0, 43.0), // Southeast corner
        Coordinate(-67.0, 47.0), // Northeast corner
        Coordinate(-71.0, 47.0), // Northwest corner
        Coordinate(-71.0, 43.0) // Close the ring
      ))

      // Find books within the bounding box
      val withinResults = repository.findByLocationWithin(maineBox)

      println(s"Within results: ${withinResults.size}")
    }
// end::within-usage[]

// tag::intersects-usage[]
object IntersectsExample:

  def main(args: Array[String]): Unit =
    scala.util.Using.resource(ApplicationContext.run()) { ctx =>
      val repository = ctx.getBean(classOf[IndexedBookRepository])
      val factory = GeometryFactory()

      // Create a line that crosses Maine
      // Coordinates must be in (longitude, latitude) order
      val line = factory.createLineString(Array(
        Coordinate(-70.0, 44.0),
        Coordinate(-68.0, 46.0)
      ))

      // Find books whose location intersects the line
      val intersectsResults = repository.findByLocationIntersects(line)

      println(s"Intersects results: ${intersectsResults.size}")
    }
// end::intersects-usage[]
