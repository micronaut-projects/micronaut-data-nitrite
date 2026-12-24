package example

import io.micronaut.data.event.{EntityEventContext, EntityEventListener}
import jakarta.inject.Singleton

// tag::pre-persist-listener[]
@Singleton
class VetoTimestampedRecordListener extends EntityEventListener[TimestampedRecord]:

  override def prePersist(context: EntityEventContext[TimestampedRecord]): Boolean =
    context.getEntity.name != "veto-me"
// end::pre-persist-listener[]
