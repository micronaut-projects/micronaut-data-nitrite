package example

import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

import java.util.UUID

@NitriteRepository
trait WidgetRepository extends CrudRepository[Widget, UUID]:

  def findByName(name: String): List[Widget]
