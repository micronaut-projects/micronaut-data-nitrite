/*
 * Copyright 2017-2026 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.data.nitrite.runtime.write;

import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.core.beans.BeanProperty;
import io.micronaut.data.model.runtime.RuntimePersistentProperty;
import io.micronaut.data.nitrite.runtime.NitriteOperationsHelper;
import io.micronaut.data.nitrite.runtime.TemporalVersions;
import io.micronaut.data.nitrite.runtime.query.NitriteFilterUtils;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.collection.NitriteCollection;
import org.dizitart.no2.collection.UpdateOptions;
import org.dizitart.no2.filters.Filter;

import java.util.Objects;

/**
 * Collection-level primitives used by the Jakarta Data CRUD implementation.
 *
 * <p>An identity is resolved by one filter, because this provider stores an identity the Nitrite
 * document key can hold as that key and every other identity in the indexed identity field. No
 * operation here enables Nitrite's {@code insertIfAbsent} option: Jakarta Data {@code save}
 * resolves an insert from an update by looking the identity up first, and {@code update} never
 * inserts.</p>
 *
 */
@Internal
final class NitriteCrudOperations {

    private NitriteCrudOperations() {
    }

    static boolean exists(NitriteCollection collection, Filter identityFilter) {
        return collection.find(identityFilter).firstOrNull() != null;
    }

    static long update(NitriteCollection collection,
                       Filter identityFilter,
                       Document document,
                       NitriteOperationsHelper helper) {
        /*
         * Nitrite's WriteResult deliberately reports zero when the update document contains no
         * mutable fields (for example, a document containing only the Nitrite key). That case
         * counts the matching entity without writing. All other updates use Nitrite's atomic
         * match and write so a concurrent version change cannot be reported as a success.
         */
        if (document.size() == 0 || (document.size() == 1 && document.hasId())) {
            helper.logFind(collection.getName(), identityFilter);
            return exists(collection, identityFilter) ? 1 : 0;
        }
        helper.logUpdate(collection.getName(), identityFilter, document);
        return collection.update(identityFilter, document, UpdateOptions.updateOptions(false)).getAffectedCount();
    }

    /**
     * Narrows an identity filter to the version an optimistic-lock write expects, so the single and
     * batch writes of a versioned entity share one lock predicate.
     */
    static Filter withVersion(Filter identityFilter, RuntimePersistentProperty<?> versionProp,
                              @Nullable Object version, NitriteOperationsHelper helper) {
        return Filter.and(identityFilter, NitriteFilterUtils.eq(versionProp.getPersistedName(), helper.toFilterValue(version)));
    }

    /**
     * Moves a temporal version that the clock left at or before the previous one past it.
     *
     * @param entity   the entity, holding the version that its update generated
     * @param version  the version property
     * @param previous the version that the update replaces
     * @param <T>      the entity type
     * @return the entity, or its replacement when it is immutable
     */
    static <T> T advanceTemporalVersion(T entity, BeanProperty<T, Object> version, @Nullable Object previous) {
        Object generated = version.get(entity);
        Object next = TemporalVersions.next(previous, generated);
        return Objects.equals(next, generated) ? entity : version.withValue(entity, next);
    }

    static long remove(NitriteCollection collection, Filter identityFilter) {
        return collection.remove(identityFilter, false).getAffectedCount();
    }
}
