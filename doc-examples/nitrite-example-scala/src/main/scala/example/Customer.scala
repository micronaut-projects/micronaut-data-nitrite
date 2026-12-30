package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity}

// tag::customer[]
@MappedEntity
case class Customer(name: String, address: Address, @Id @GeneratedValue var id: String = null)
// end::customer[]
