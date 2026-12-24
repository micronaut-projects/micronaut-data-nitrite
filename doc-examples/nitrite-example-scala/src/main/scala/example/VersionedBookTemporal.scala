package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Version}

import java.time.Instant
import scala.compiletime.uninitialized

// tag::versioned-book-temporal[]
@MappedEntity
class VersionedBookTemporal(var title: String):

  @Id
  @GeneratedValue
  var id: String = uninitialized

  @Version
  var version: Instant = uninitialized // <1>
// end::versioned-book-temporal[]
