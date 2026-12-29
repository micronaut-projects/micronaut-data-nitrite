import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { LocalDate } from "java:java.time";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { PersonWithDateOfBirth } from "./PersonWithDateOfBirth";
import { PersonWithDateOfBirthRepository } from "./PersonWithDateOfBirthRepository";

@MicronautTest({ transactional: false })
export class NamingStrategySpec {
    @Inject repository!: PersonWithDateOfBirthRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.repository.deleteAll();
    }

    @Test
    async testSnakeCaseNaming(): Promise<void> {
        const alice = await this.repository.save(new PersonWithDateOfBirth("Alice", LocalDate.of(1990, 5, 15)));

        const saved = (await this.repository.findById(alice.id!)).orElseThrow();
        Assertions.assertEquals(LocalDate.of(1990, 5, 15), saved.dateOfBirth);
        Assertions.assertEquals(1, this.repository.countByName("Alice"));
        Assertions.assertEquals(0, this.repository.countByName("Bob"));
    }
}
