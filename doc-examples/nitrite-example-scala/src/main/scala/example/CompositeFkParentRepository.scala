package example

import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

@NitriteRepository
trait CompositeFkParentRepository extends CrudRepository[CompositeFkParent, String]
