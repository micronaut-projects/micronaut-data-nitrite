package example

import io.micronaut.core.annotation.Introspected
import io.micronaut.data.annotation.Embeddable

// tag::projectId[]
@Embeddable
@Introspected
case class ProjectId(departmentId: Int, projectNumber: Int)
// end::projectId[]
