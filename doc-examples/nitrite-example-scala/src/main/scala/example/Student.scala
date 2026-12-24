package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Relation}

// tag::student[]
import java.util.{HashSet, Set as JSet}
import scala.compiletime.uninitialized

// end::student[]

// tag::student[]
@MappedEntity
class Student(var name: String):

  @Id
  @GeneratedValue
  var id: String = uninitialized

  @Relation(value = Relation.Kind.MANY_TO_MANY, mappedBy = "students")
  var books: JSet[Book] = HashSet() // <1>
// end::student[]
