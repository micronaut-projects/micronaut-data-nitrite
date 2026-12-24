package example

import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository
import io.micronaut.data.repository.jpa.JpaSpecificationExecutor

import java.util.Optional

@NitriteRepository
trait StudentRepository extends CrudRepository[Student, String], JpaSpecificationExecutor[Student]:

  def findByName(name: String): Optional[Student]
