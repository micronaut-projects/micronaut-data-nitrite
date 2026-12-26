package io.micronaut.data.nitrite.repository;

import io.micronaut.data.annotation.Id;
import io.micronaut.data.annotation.Version;
import io.micronaut.data.nitrite.annotation.NitriteRepository;
import io.micronaut.data.nitrite.model.IntegerVersionedBook;
import io.micronaut.data.repository.CrudRepository;

@NitriteRepository
public interface IntegerVersionedBookRepository extends CrudRepository<IntegerVersionedBook, String> {

    // The parameter name differs from the name of the version property on purpose.
    long updateTitle(@Id String id, @Version Integer expected, String title);

    long updateByIdAndVersion(String id, Integer version, String title);
}
