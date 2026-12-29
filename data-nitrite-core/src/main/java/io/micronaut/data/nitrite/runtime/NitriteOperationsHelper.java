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
package io.micronaut.data.nitrite.runtime;

import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.core.beans.BeanProperty;
import io.micronaut.data.model.Sort;
import io.micronaut.data.model.runtime.RuntimePersistentProperty;
import io.micronaut.data.nitrite.model.query.builder.NitriteSortKey;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.collection.NitriteCollection;
import org.dizitart.no2.filters.Filter;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Interface for callbacks to DefaultNitriteRepositoryOperations.
 *
 * @since 5.2.0
 */
@Internal
public interface NitriteOperationsHelper {

    /**
     * Rejects a write when the active transaction is read-only.
     *
     * @since 5.2.0
     */
    void checkWritable();

    /**
     * Executes a write under the active transaction's write guard, if present.
     *
     * @param write the operation to execute
     * @param <T> the result type
     * @return the write result
     */
    <T> T executeWrite(Supplier<T> write);

    /**
     * Limits a transactional delete-all to documents found at execution time.
     *
     * @param collection the target collection
     * @param filter the requested deletion filter
     * @return the filter to pass to Nitrite
     */
    Filter resolveDeleteFilter(NitriteCollection collection, Filter filter);

    /**
     * Gets the Nitrite collection for the specified type.
     *
     * @param type the entity type
     * @return the Nitrite collection
     */
    NitriteCollection getCollection(Class<?> type);


    /**
     * Generates an ID for the entity if necessary.
     *
     * @param entity the entity
     * @param type the entity type
     * @param <T> the entity type
     */
    <T> void generateIdIfNecessary(T entity, Class<T> type);

    /**
     * Updates the entity ID property.
     *
     * @param property the ID property
     * @param entity the entity
     * @param id the ID value
     * @param <T> the entity type
     * @return the updated entity
     */
    <T> T updateEntityId(BeanProperty<T, Object> property, T entity, Object id);

    /**
     * Converts a value for use in a filter.
     *
     * @param value the value to convert
     * @return the converted value
     */
    @Nullable Object toFilterValue(@Nullable Object value);

    /**
     * Computes the value of an auto-populated property.
     *
     * @param property the property
     * @param previousValue the value the property had, if known
     * @return the value to store
     * @since 5.2.0
     */
    @Nullable Object autoPopulate(RuntimePersistentProperty<?> property, @Nullable Object previousValue);

    /**
     * Logs an insert operation.
     *
     * @param collection the collection name
     * @param doc the document being inserted
     */
    void logInsert(String collection, Object doc);

    /**
     * Logs an update operation.
     *
     * @param collection the collection name
     * @param filter the update filter
     * @param update the update document
     */
    void logUpdate(String collection, Filter filter, Document update);

    /**
     * Logs a find operation.
     *
     * @param collection the collection name
     * @param filter the find filter
     */
    void logFind(String collection, Filter filter);

    /**
     * Logs a delete operation.
     *
     * @param collection the collection name
     * @param filter the delete filter
     */
    void logDelete(String collection, Filter filter);

    /**
     * Parses the sort a query carries, whether it is a Nitrite JSON filter or a SQL-shaped
     * generated query.
     *
     * @param queryString the query string
     * @return the parsed sort
     */
    @Nullable Sort parseSortFromQuery(@Nullable String queryString);

    /**
     * Parses a sort from query hints.
     *
     * @param hints the query hints
     * @return the parsed sort
     */
    @Nullable Sort parseSortFromHints(@Nullable Map<String, Object> hints);

    /**
     * Parses the sort a query carries as sort keys, which unlike a {@link Sort} can also carry a
     * key computed per document and a null placement Nitrite does not order by on its own.
     *
     * @param queryString the query string
     * @return the sort keys, empty when the query carries no sort
     */
    List<NitriteSortKey> parseSortKeysFromQuery(@Nullable String queryString);

    /**
     * Parses the sort of query hints as sort keys.
     *
     * @param hints the query hints
     * @return the sort keys, empty when the hints carry no sort
     */
    List<NitriteSortKey> parseSortKeysFromHints(@Nullable Map<String, Object> hints);
}
