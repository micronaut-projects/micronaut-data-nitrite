package example

import io.micronaut.data.annotation.{GeneratedValue, Id, Index, MappedEntity}

// tag::unique-index[]
@MappedEntity
case class CatalogItem(
  @Index(columns = Array("sku"), unique = true) sku: String,
  name: String,
  @Id @GeneratedValue var id: String = null
)
// end::unique-index[]
