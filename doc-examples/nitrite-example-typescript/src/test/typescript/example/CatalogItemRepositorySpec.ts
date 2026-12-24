import { DataAccessException } from "java:io.micronaut.data.exceptions";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { UniqueConstraintException } from "java:org.dizitart.no2.exceptions";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { CatalogItem } from "./CatalogItem";
import { CatalogItemRepository } from "./CatalogItemRepository";

@MicronautTest({ transactional: false })
export class CatalogItemRepositorySpec {
    @Inject repository!: CatalogItemRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.repository.deleteAll();
    }

    // tag::unique-index-usage[]
    @Test
    async testUniqueIndexRejectsDuplicate(): Promise<void> {
        await this.repository.save(new CatalogItem("SKU-100", "Widget"));

        try {
            await this.repository.save(new CatalogItem("SKU-100", "Different Widget"));
        } catch (e) {
            Assertions.assertTrue(e instanceof DataAccessException && e.getCause() instanceof UniqueConstraintException);
            return;
        }
        Assertions.fail("The duplicate was saved");
    }
    // end::unique-index-usage[]
}
