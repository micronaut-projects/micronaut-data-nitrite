package example

import io.micronaut.data.annotation.{GeneratedValue, Id, Index, MappedEntity}
import io.micronaut.data.nitrite.annotation.{FullTextIndex, SpatialIndex}
import org.locationtech.jts.geom.Geometry

// tag::spatial-index[]
import scala.compiletime.uninitialized

// end::spatial-index[]

// tag::compound-index[]
@MappedEntity
@Index(name = "book_title_pages", columns = Array("title", "pages"))
class IndexedBook(
  // end::compound-index[]
  // tag::property-index[]
  @Index(columns = Array("title"))
  var title: String,
  // end::property-index[]
  // tag::compound-index[]
  var pages: Int
):
// end::compound-index[]

  @Id
  @GeneratedValue
  var id: String = uninitialized

  @FullTextIndex
  var description: String = uninitialized

  // tag::spatial-index[]
  @SpatialIndex
  var location: Geometry = uninitialized
  // end::spatial-index[]
