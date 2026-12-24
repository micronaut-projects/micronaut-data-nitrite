package io.micronaut.data.nitrite.repository;

import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.Version;
import io.micronaut.data.nitrite.annotation.NitriteRepository;
import io.micronaut.data.nitrite.model.TimestampedRecord;
import io.micronaut.data.repository.CrudRepository;

@NitriteRepository
public interface TimestampedRecordRepository extends CrudRepository<TimestampedRecord, String> {

    long updateName(@Id String id, @Version Long version, String name);

    long updateName(@Id String id, String name);
}
