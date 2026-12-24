import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { CompositeFkChild } from "./CompositeFkChild";
import { CompositeFkChildRepository } from "./CompositeFkChildRepository";
import { CompositeFkParent } from "./CompositeFkParent";
import { CompositeFkParentRepository } from "./CompositeFkParentRepository";

@MicronautTest({ transactional: false })
export class CompositeFkAssociationSpec {
    @Inject parentRepository!: CompositeFkParentRepository;
    @Inject childRepository!: CompositeFkChildRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.childRepository.deleteAll();
        await this.parentRepository.deleteAll();
    }

    // tag::composite-fk-usage[]
    @Test
    async testCompositeForeignKeyJoin(): Promise<void> {
        const parent = await this.parentRepository.save(new CompositeFkParent("tenant-a", 42));
        await this.childRepository.save(new CompositeFkChild("child-a", parent));

        const child = this.childRepository.findByName("child-a")!;

        Assertions.assertEquals("tenant-a", child.parent.tenantId);
        Assertions.assertEquals(42, child.parent.refId);
    }
    // end::composite-fk-usage[]
}
