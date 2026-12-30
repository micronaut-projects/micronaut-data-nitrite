package example

import io.micronaut.data.annotation.Query
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository
import org.locationtech.jts.geom.{Geometry, LineString, Polygon}

/** Repository for `IndexedBook` demonstrating full-text and spatial queries. */
@NitriteRepository
trait IndexedBookRepository extends CrudRepository[IndexedBook, String]:

  /** Searches books by description text (full-text search). */
  // tag::text-query[]
  @Query("""{"description": {"$text": :text}}""")
  def searchByDescription(text: String): List[IndexedBook]
  // end::text-query[]

  /** Finds books near a location using the spatial $near filter. */
  // tag::near-query[]
  @Query("""{"location": {"$near": {"center": :location, "distance": :maxDistance}}}""")
  def findByLocationNearQuery(location: Geometry, maxDistance: Double): List[IndexedBook]
  // end::near-query[]

  // tag::derived-spatial[]
  def findByLocationNear(location: Geometry, maxDistance: Double): List[IndexedBook]

  // Books within a geometry using the spatial $within filter
  // tag::within-query[]
  @Query("""{"location": {"$within": :area}}""")
  def findByLocationWithin(area: Polygon): List[IndexedBook]
  // end::within-query[]

  def findByLocationGeoWithin(area: Geometry): List[IndexedBook]

  // Books intersecting a geometry using the spatial $intersects filter
  // tag::intersects-query[]
  @Query("""{"location": {"$intersects": :geometry}}""")
  def findByLocationIntersects(geometry: LineString): List[IndexedBook]
  // end::intersects-query[]

  def findByLocationGeoIntersects(geometry: Geometry): List[IndexedBook]
  // end::derived-spatial[]
