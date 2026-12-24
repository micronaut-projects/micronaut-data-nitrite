package example

import io.micronaut.data.annotation.Id
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

// tag::versioned-repository-declaration[]
@NitriteRepository
trait VersionedBookRepository extends CrudRepository[VersionedBook, String] {
// end::versioned-repository-declaration[]

  // tag::versioned-repository[]
  // Partial update, which does not check the version
  def updateTitle(@Id id: String, title: String, version: Long): Unit

  // Partial delete with version check
  def delete(@Id id: String, version: Long): Unit
  // end::versioned-repository[]

// tag::versioned-repository-declaration[]
}
// end::versioned-repository-declaration[]
