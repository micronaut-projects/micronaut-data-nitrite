package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity, Relation}
import io.micronaut.data.annotation.sql.{JoinColumn, JoinColumns}

// tag::composite-fk-child[]
@MappedEntity
case class CompositeFkChild(
  name: String,
  @Relation(Relation.Kind.MANY_TO_ONE)
  @JoinColumns(
    Array(
      new JoinColumn(name = "fk_tenant_id", referencedColumnName = "tenantId"),
      new JoinColumn(name = "fk_ref_id", referencedColumnName = "refId")
    )
  )
  parent: CompositeFkParent,
  @Id @GeneratedValue var id: String = null
)
// end::composite-fk-child[]
