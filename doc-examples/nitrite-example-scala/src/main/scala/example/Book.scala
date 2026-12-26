package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Relation}

// tag::book-many-to-many[]
import java.util.{HashSet, Set as JSet}

// end::book-many-to-many[]
// tag::book[]
// tag::book-many-to-one[]
import scala.compiletime.uninitialized

// end::book-many-to-one[]
// end::book[]

// tag::book[]
@MappedEntity
class Book(var title: String):

  @Id
  @GeneratedValue
  var id: String = uninitialized
  // end::book[]

  // tag::book-many-to-one[]
  @Relation(value = Relation.Kind.MANY_TO_ONE)
  var author: Author = uninitialized // <1>
  // end::book-many-to-one[]

  // tag::book-many-to-many[]
  @Relation(value = Relation.Kind.MANY_TO_MANY)
  var students: JSet[Student] = HashSet() // <1>
  // end::book-many-to-many[]
