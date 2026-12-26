package example

import io.micronaut.data.annotation.{Id, Version}
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

// tag::versioned-repository-declaration[]
@NitriteRepository
trait VersionedBookRepository extends CrudRepository[VersionedBook, String] {
// end::versioned-repository-declaration[]

  // tag::versioned-repository[]
  // Partial update with version check
  def updateTitle(@Id id: String, title: String, @Version version: Long): Unit

  // Partial delete with version check
  def delete(@Id id: String, @Version version: Long): Unit
  // end::versioned-repository[]

// tag::versioned-repository-declaration[]
}
// end::versioned-repository-declaration[]
