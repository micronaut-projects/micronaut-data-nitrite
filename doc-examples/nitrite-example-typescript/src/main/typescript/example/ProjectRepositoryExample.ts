import { Inject, Singleton } from "java:jakarta.inject";
import { Project } from "./Project";
import { ProjectId } from "./ProjectId";
import { ProjectRepository } from "./ProjectRepository";

@Singleton
export class ProjectRepositoryExample {
    @Inject repository!: ProjectRepository;

    // tag::useEmbeddedId[]
    async useEmbeddedId(): Promise<void> {
        const id = new ProjectId(10, 20);
        await this.repository.save(new Project(id, "Alpha"));

        await this.repository.findById(id);
        await this.repository.deleteById(id);
    }
    // end::useEmbeddedId[]
}
