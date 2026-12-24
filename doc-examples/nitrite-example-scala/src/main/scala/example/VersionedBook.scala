package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Version}

import scala.compiletime.uninitialized

// tag::versioned-book[]
@MappedEntity
class VersionedBook(var title: String):

  @Id
  @GeneratedValue
  var id: String = uninitialized

  @Version
  var version: java.lang.Long = uninitialized // <1>
// end::versioned-book[]
