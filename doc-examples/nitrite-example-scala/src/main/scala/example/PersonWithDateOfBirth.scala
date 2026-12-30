package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity}

import java.time.LocalDate

// tag::personWithDateOfBirth[]
@MappedEntity
case class PersonWithDateOfBirth(
  name: String,
  dateOfBirth: LocalDate,
  @Id @GeneratedValue var id: String = null
)
// end::personWithDateOfBirth[]
