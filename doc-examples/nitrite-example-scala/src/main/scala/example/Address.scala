package example

import io.micronaut.data.annotation.Embeddable

// tag::address[]
@Embeddable
case class Address(street: String, city: String, zipCode: String)
// end::address[]
