package example

import io.micronaut.core.annotation.Introspected

// tag::dto-projection[]
@Introspected
case class EventSummary(`type`: String, status: ExampleEvent.Status, score: java.lang.Double)
// end::dto-projection[]
