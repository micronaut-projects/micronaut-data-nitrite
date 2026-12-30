package example

import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

@NitriteRepository
trait TimestampedRecordRepository extends CrudRepository[TimestampedRecord, String]
