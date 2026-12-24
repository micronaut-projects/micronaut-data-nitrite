import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { Project } from "./Project";
import { ProjectId } from "./ProjectId";

// tag::projectRepository[]
export interface ProjectRepository extends CrudRepository<Project, ProjectId> {
}

@NitriteRepository
export abstract class ProjectRepository {
    abstract findByName(name: string): Project | null;
}
// end::projectRepository[]
