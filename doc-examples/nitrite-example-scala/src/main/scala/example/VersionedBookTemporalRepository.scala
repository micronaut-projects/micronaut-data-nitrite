package example

import io.micronaut.data.annotation.Id
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

import java.time.Instant

// tag::versioned-temporal-repository[]
@NitriteRepository
trait VersionedBookTemporalRepository extends CrudRepository[VersionedBookTemporal, String]:

  // Partial update, which does not check the version
  def updateTitle(@Id id: String, title: String, version: Instant): Unit

  // Partial delete with version check
  def delete(@Id id: String, version: Instant): Unit
// end::versioned-temporal-repository[]
