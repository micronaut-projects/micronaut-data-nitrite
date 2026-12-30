package example

import io.micronaut.core.annotation.Introspected
import io.micronaut.data.annotation.{Embeddable, GeneratedValue, Id, MappedEntity}
import io.micronaut.serde.annotation.Serdeable

import java.math.BigDecimal
import java.time.{Instant, LocalDate, LocalDateTime}
// tag::event-type-mapping[]
import java.util.{List as JList, Map as JMap, Optional}
import scala.compiletime.uninitialized

// end::event-type-mapping[]

@MappedEntity
class ExampleEvent(
  var `type`: String,
  var payload: String,
  // tag::event-type-mapping[]
  var status: ExampleEvent.Status, // <1>
  // end::event-type-mapping[]
  // tag::event-type-mapping[]
  var amount: BigDecimal // <3>
  // end::event-type-mapping[]
):

  @Id
  @GeneratedValue
  var id: String = uninitialized

  var priority: Integer = uninitialized
  var score: java.lang.Double = uninitialized

  // tag::event-type-mapping[]
  var eventDate: LocalDate = uninitialized // <2>
  var eventDateTime: LocalDateTime = uninitialized // <2>
  var occurredAt: Instant = uninitialized // <2>
  var data: Array[Byte] = uninitialized // <4>
  var tags: JList[String] = uninitialized // <5>
  var metadata: JMap[String, String] = uninitialized // <6>
  var attempts: JMap[String, ExampleEvent.EventAttempt] = uninitialized // <6>
  var note: Optional[String] = uninitialized // <7>
  var location: ExampleEvent.EventLocation = uninitialized // <8>
  // end::event-type-mapping[]

object ExampleEvent:

  enum Status extends java.lang.Enum[Status]:
    case ACTIVE, INACTIVE, PENDING

  @Embeddable
  case class EventLocation(region: String, zone: String)

  @Introspected
  @Serdeable
  case class EventAttempt(handler: String, retries: Int)
