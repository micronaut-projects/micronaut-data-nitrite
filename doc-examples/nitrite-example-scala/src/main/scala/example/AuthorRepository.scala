package example

import io.micronaut.data.annotation.Join
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

import java.util.Optional

// tag::join-example[]
@NitriteRepository
trait AuthorRepository extends CrudRepository[Author, String]:

  // Fetch books when finding by ID
  @Join("books")
  override def findById(id: String): Optional[Author]

  // Fetch books when searching by name
  @Join("books")
  def searchByName(name: String): Optional[Author]

  // Fetch all authors with their books eagerly loaded
  @Join("books")
  override def findAll(): java.util.List[Author]

  // tag::reverse-lookup[]
  // Find authors by their book's title (reverse lookup on ONE_TO_MANY)
  def findByBooksTitle(title: String): Optional[Author]
  // end::reverse-lookup[]
// end::join-example[]
