import { Pageable, Sort } from "java:io.micronaut.data.model";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, BeforeEach, Test } from "java:org.junit.jupiter.api";
import { Person } from "./Person";
import { interestsContains, PersonRepository } from "./PersonRepository";
import { PersonRepositoryExample } from "./PersonRepositoryExample";

@MicronautTest({ transactional: false })
export class PersonRepositorySpec {
    @Inject personRepository!: PersonRepository;
    @Inject example!: PersonRepositoryExample;

    @BeforeEach
    async setup(): Promise<void> {
        await this.personRepository.saveAll([
            new Person("Josh", 22, ["sports", "music"]),
            new Person("Denis", 13),
            new Person("John", 35)
        ]);
    }

    @AfterEach
    async cleanup(): Promise<void> {
        await this.personRepository.deleteAll();
    }

    @Test
    testFind(): void {
        Assertions.assertEquals("13,2,1,1,2", this.example.query());
        Assertions.assertEquals("Josh", names(this.personRepository.findAll(interestsContains("music"))));
    }

    @Test
    async testSortingAndPagination(): Promise<void> {
        const page = this.example.sortingAndPagination();
        Assertions.assertEquals(2, page.getTotalSize());
        Assertions.assertEquals("Denis,Josh", names(page.getContent()));

        const byName = Sort.of(Sort.Order.asc("name"));
        Assertions.assertEquals("Denis,John,Josh", names(await this.personRepository.findAll(byName)));
        const firstPage = await this.personRepository.findAll(Pageable.from(0, 2, byName));
        Assertions.assertEquals(3, firstPage.getTotalSize());
        Assertions.assertEquals("Denis,John", names(firstPage.getContent()));
    }

    @Test
    async testUpdate(): Promise<void> {
        Assertions.assertEquals(1, this.example.update());
        Assertions.assertEquals("John,Josh,Steven", await this.allNames());
    }

    @Test
    async testDelete(): Promise<void> {
        Assertions.assertEquals(1, this.example.delete());
        Assertions.assertEquals("John,Josh", await this.allNames());
    }

    private async allNames(): Promise<string> {
        return names(await this.personRepository.findAll(Sort.of(Sort.Order.asc("name"))));
    }
}

function names(people: Iterable<Person>): string {
    return [...people].map(person => person.name).join();
}
