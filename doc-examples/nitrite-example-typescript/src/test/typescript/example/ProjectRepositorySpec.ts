import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { Project } from "./Project";
import { ProjectId } from "./ProjectId";
import { ProjectRepository } from "./ProjectRepository";
import { ProjectRepositoryExample } from "./ProjectRepositoryExample";

@MicronautTest({ transactional: false })
export class ProjectRepositorySpec {
    @Inject repository!: ProjectRepository;
    @Inject example!: ProjectRepositoryExample;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.repository.deleteAll();
    }

    @Test
    async testCompositeId(): Promise<void> {
        await this.repository.saveAll([
            new Project(new ProjectId(1, 100), "Project Alpha"),
            new Project(new ProjectId(2, 200), "Project Beta")
        ]);

        Assertions.assertEquals("Project Alpha", (await this.repository.findById(new ProjectId(1, 100))).orElseThrow().name);
        Assertions.assertEquals(200, this.repository.findByName("Project Beta")!.projectId.projectNumber);

        await this.repository.deleteById(new ProjectId(1, 100));
        Assertions.assertFalse(await this.repository.existsById(new ProjectId(1, 100)));
        Assertions.assertEquals(1, await this.repository.count());
    }

    @Test
    async testExample(): Promise<void> {
        await this.example.useEmbeddedId();
        Assertions.assertEquals(0, await this.repository.count());
    }
}
