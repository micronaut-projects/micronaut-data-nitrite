package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity}

import java.util.UUID

// tag::uuid-widget[]
@MappedEntity("widgets")
case class Widget(name: String, @Id @GeneratedValue var id: UUID = null)
// end::uuid-widget[]
