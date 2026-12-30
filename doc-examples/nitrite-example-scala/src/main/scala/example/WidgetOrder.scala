package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Relation}

import java.util.UUID

// tag::uuid-widget-order[]
@MappedEntity
case class WidgetOrder(
  orderNumber: String,
  @Relation(Relation.Kind.MANY_TO_ONE) widget: Widget,
  @Id @GeneratedValue var id: UUID = null
)
// end::uuid-widget-order[]
