import { EmbeddedId, MappedEntity } from "java:io.micronaut.data.annotation";
import { ProjectId } from "./ProjectId";

// tag::project[]
@MappedEntity("projects")
export class Project {
    constructor(@EmbeddedId public projectId: ProjectId, public name: string) {
    }
}
// end::project[]
