package example

import io.micronaut.data.annotation.{Id, Version}
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

import java.time.Instant

// tag::versioned-temporal-repository[]
@NitriteRepository
trait VersionedBookTemporalRepository extends CrudRepository[VersionedBookTemporal, String]:

  // Partial update with version check
  def updateTitle(@Id id: String, title: String, @Version version: Instant): Unit

  // Partial delete with version check
  def delete(@Id id: String, @Version version: Instant): Unit
// end::versioned-temporal-repository[]
