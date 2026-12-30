package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Version}

import java.time.Instant
// tag::versioned-book-temporal[]
import scala.compiletime.uninitialized

// end::versioned-book-temporal[]

// tag::versioned-book-temporal[]
@MappedEntity
class VersionedBookTemporal(var title: String):

  @Id
  @GeneratedValue
  var id: String = uninitialized

  @Version
  var version: Instant = uninitialized // <1>
// end::versioned-book-temporal[]
