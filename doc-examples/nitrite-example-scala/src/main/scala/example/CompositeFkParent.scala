package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity}

// tag::composite-fk-parent[]
@MappedEntity
case class CompositeFkParent(
  tenantId: String,
  refId: Long,
  @Id @GeneratedValue var id: String = null
)
// end::composite-fk-parent[]
