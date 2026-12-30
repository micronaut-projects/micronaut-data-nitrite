package example

import jakarta.inject.Singleton

/** The usage examples of the guide, run by `UsageExamplesTest`. */
@Singleton
class ProjectRepositoryExample(repository: ProjectRepository):

  // tag::useEmbeddedId[]
  def useEmbeddedId(): Unit =
    val id = ProjectId(10, 20)
    repository.save(Project(id, "Alpha"))
    repository.findById(id)
    repository.deleteById(id)
  // end::useEmbeddedId[]
