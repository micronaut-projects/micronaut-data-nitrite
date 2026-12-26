package example

import io.micronaut.data.annotation.{EmbeddedId, MappedEntity}

// tag::project[]
@MappedEntity("projects")
case class Project(@EmbeddedId projectId: ProjectId, name: String)
// end::project[]
