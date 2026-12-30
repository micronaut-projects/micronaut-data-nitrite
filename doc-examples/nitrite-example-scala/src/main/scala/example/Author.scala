package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Relation}

// tag::author[]
import java.util.{HashSet, Set as JSet}
import scala.compiletime.uninitialized

// end::author[]

// tag::author[]
@MappedEntity
class Author(var name: String):

  @Id
  @GeneratedValue
  var id: String = uninitialized

  @Relation(value = Relation.Kind.ONE_TO_MANY, mappedBy = "author", cascade = Array(Relation.Cascade.PERSIST))
  var books: JSet[Book] = HashSet() // <1>
// end::author[]
