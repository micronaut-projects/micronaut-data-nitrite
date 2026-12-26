package example

import io.micronaut.data.annotation.{GeneratedValue, Id, MappedEntity}

@MappedEntity
case class TimestampedRecord(name: String, @Id @GeneratedValue var id: String = null)
