import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { TimestampedRecord } from "./TimestampedRecord";
import { TimestampedRecordRepository } from "./TimestampedRecordRepository";

@MicronautTest({ transactional: false })
export class TimestampedRecordRepositorySpec {
    @Inject repository!: TimestampedRecordRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.repository.deleteAll();
    }

    // tag::pre-persist-listener-usage[]
    @Test
    async testPrePersistListenerCanVeto(): Promise<void> {
        await this.repository.saveAll([
            new TimestampedRecord("keep"),
            new TimestampedRecord("veto-me")
        ]);

        const records = [...await this.repository.findAll()];

        Assertions.assertEquals(1, records.length);
        Assertions.assertEquals("keep", records[0].name);
    }
    // end::pre-persist-listener-usage[]
}
