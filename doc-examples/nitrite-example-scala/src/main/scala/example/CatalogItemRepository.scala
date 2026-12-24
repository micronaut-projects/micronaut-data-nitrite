package example

import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

@NitriteRepository
trait CatalogItemRepository extends CrudRepository[CatalogItem, String]
