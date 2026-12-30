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
package io.micronaut.data.nitrite.runtime.read;

import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.core.beans.BeanProperty;
import io.micronaut.core.convert.ConversionService;
import io.micronaut.data.annotation.Join;
import io.micronaut.data.annotation.Relation;
import io.micronaut.data.model.Association;
import io.micronaut.data.model.query.JoinPath;
import io.micronaut.data.model.runtime.RuntimeAssociation;
import io.micronaut.data.model.runtime.RuntimePersistentEntity;
import io.micronaut.data.model.runtime.RuntimePersistentProperty;
import io.micronaut.data.nitrite.runtime.NitriteOperationsHelper;
import io.micronaut.data.nitrite.runtime.mapping.CompositeJoinColumn;
import io.micronaut.data.nitrite.runtime.mapping.NitriteEntityMapper;
import io.micronaut.data.nitrite.runtime.query.NitriteFilterUtils;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.collection.NitriteCollection;
import org.dizitart.no2.filters.Filter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Fetches joined associations for query results.
 *
 * @since 5.2.0
 */
@Internal
public final class JoinFetcher {

    private final NitriteEntityMapper entityMapper;
    private final Function<Class<?>, NitriteCollection> collectionFactory;
    private final Function<Class<?>, RuntimePersistentEntity<?>> entityFactory;
    private final ConversionService conversionService;
    private final NitriteOperationsHelper helper;

    /**
     * Creates a join fetcher.
     *
     * @param entityMapper The entity mapper
     * @param collectionFactory The collection factory
     * @param entityFactory The persistent entity factory
     * @param conversionService The conversion service
     * @param helper The operations helper that logs each executed operation
     */
    public JoinFetcher(NitriteEntityMapper entityMapper,
                       Function<Class<?>, NitriteCollection> collectionFactory,
                       Function<Class<?>, RuntimePersistentEntity<?>> entityFactory,
                       ConversionService conversionService,
                       NitriteOperationsHelper helper) {
        this.entityMapper = entityMapper;
        this.collectionFactory = collectionFactory;
        this.entityFactory = entityFactory;
        this.conversionService = conversionService;
        this.helper = helper;
    }

    /**
     * Fetches the requested associations for the given entities.
     *
     * @param entities The entities to populate
     * @param joinPaths The association paths to fetch
     * @param entityType The root entity type
     * @param <R> The entity type
     */
    public <R> void fetch(@Nullable List<R> entities, @Nullable Set<JoinPath> joinPaths, Class<?> entityType) {
        if (entities == null || entities.isEmpty() || joinPaths == null || joinPaths.isEmpty()) {
            return;
        }
        List<String> paths = joinPaths.stream()
            .map(JoinPath::getPath)
            .toList();
        fetchForEntity(entities, entityFactory.apply(entityType), paths);
    }

    /**
     * Tests the required joins of a search hit before its entity is loaded.
     * @param document the root document
     * @param joinPaths the required and optional join paths
     * @return whether each required path reaches a matching document
     */
    public boolean matchesInnerJoins(Document document, Set<JoinPath> joinPaths) {
        return joinPaths.stream()
            .filter(JoinFetcher::isInnerJoin)
            .allMatch(path -> hasJoinedDocument(document, path.getAssociationPath(), 0));
    }

    /**
     * Whether the join requires a matching association, including when it fetches the association.
     * @param path the joined path
     * @return whether the join restricts the result set
     */
    public static boolean isInnerJoin(JoinPath path) {
        return path.getJoinType() == Join.Type.INNER || path.getJoinType() == Join.Type.INNER_FETCH;
    }

    private boolean hasJoinedDocument(Document document, Association[] path, int depth) {
        if (depth == path.length) {
            return true;
        }
        RuntimeAssociation<?> association = (RuntimeAssociation<?>) path[depth];
        for (Document joined : joinedDocuments(document, association)) {
            if (hasJoinedDocument(joined, path, depth + 1)) {
                return true;
            }
        }
        return false;
    }

    private Iterable<Document> joinedDocuments(Document document, RuntimeAssociation<?> association) {
        RuntimePersistentEntity<?> associated = association.getAssociatedEntity();
        Class<?> associatedType = associated.getIntrospection().getBeanType();
        String mappedBy = association.getAnnotationMetadata().stringValue(Relation.class, "mappedBy").orElse(null);
        if (mappedBy != null && (association.getKind() == Relation.Kind.ONE_TO_MANY
            || association.getKind() == Relation.Kind.MANY_TO_MANY)) {
            return inverseJoinDocuments(document, association, mappedBy, associated);
        }
        Object value = document.get(association.getPersistedName());
        if (value == null) {
            value = document.get(association.getName());
        }
        if (value == null) {
            List<CompositeJoinColumn> columns = entityMapper.getCompositeJoinColumns(
                association.getOwner().getIntrospection().getBeanType(), association.getName());
            List<Filter> filters = new ArrayList<>(columns.size());
            for (CompositeJoinColumn column : columns) {
                Object localValue = document.get(column.localName());
                if (localValue == null) {
                    return List.of();
                }
                String field = entityMapper.normalizeFieldName(column.referencedProperty(), associated);
                filters.add(NitriteFilterUtils.eq(field, localValue));
            }
            if (filters.isEmpty()) {
                return List.of();
            }
            Filter filter = filters.size() == 1 ? filters.getFirst() : Filter.and(filters.toArray(Filter[]::new));
            return findJoined(associatedType, filter);
        }
        List<Document> documents = new ArrayList<>();
        Iterable<?> values = value instanceof Iterable<?> items && !(value instanceof Document) ? items : List.of(value);
        for (Object item : values) {
            if (item instanceof Document embedded) {
                documents.add(embedded);
            } else if (item != null) {
                for (Document joined : findJoined(associatedType, entityMapper.idEqualsFilter(associatedType, item))) {
                    documents.add(joined);
                }
            }
        }
        return documents;
    }

    private Iterable<Document> inverseJoinDocuments(Document document, RuntimeAssociation<?> association, String mappedBy,
                                                     RuntimePersistentEntity<?> associated) {
        RuntimePersistentEntity<?> owner = association.getOwner();
        Class<?> associatedType = associated.getIntrospection().getBeanType();
        if (owner.hasCompositeIdentity()) {
            List<CompositeJoinColumn> columns = entityMapper.getCompositeJoinColumns(associatedType, mappedBy);
            if (columns.isEmpty()) {
                return List.of();
            }
            Filter filter = compositeParentFilter(columns,
                column -> document.get(entityMapper.normalizeFieldName(column.referencedProperty(), owner)), associated);
            return filter == null ? List.of() : findJoined(associatedType, filter);
        }
        RuntimePersistentProperty<?> backReference = associated.getPropertyByName(mappedBy);
        Object id = document.get(NitriteEntityMapper.ID_FIELD);
        if (backReference == null || id == null) {
            return List.of();
        }
        String field = entityMapper.normalizeFieldName(backReference.getName(), associated);
        return findJoined(associatedType, backReferenceFilter(field, List.of(id)));
    }

    private Iterable<Document> findJoined(Class<?> type, Filter filter) {
        NitriteCollection collection = collectionFactory.apply(type);
        helper.logFind(collection.getName(), filter);
        return collection.find(filter);
    }

    private void fetchForEntity(@Nullable List<?> entities, RuntimePersistentEntity<?> persistentEntity, @Nullable List<String> paths) {
        if (entities == null || entities.isEmpty() || paths == null || paths.isEmpty()) {
            return;
        }
        for (Map.Entry<String, List<String>> entry : splitPaths(paths).entrySet()) {
            List<Object> children = fetchSingleLevel(entities, persistentEntity, entry.getKey());
            if (!entry.getValue().isEmpty() && !children.isEmpty()) {
                var assocProp = persistentEntity.getPropertyByName(entry.getKey());
                if (assocProp instanceof RuntimeAssociation<?> association) {
                    fetchForEntity(children, association.getAssociatedEntity(), entry.getValue());
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<Object> fetchSingleLevel(List<?> entities, RuntimePersistentEntity<?> persistentEntity, String associationName) {
        var assocProp = persistentEntity.getPropertyByName(associationName);
        if (!(assocProp instanceof RuntimeAssociation<?> association)) {
            return List.of();
        }

        var kind = association.getKind();
        if (kind != Relation.Kind.ONE_TO_MANY && kind != Relation.Kind.MANY_TO_MANY) {
            return List.of();
        }

        String mappedBy = association.getAnnotationMetadata()
            .stringValue(Relation.class, "mappedBy").orElse(null);
        if (mappedBy == null) {
            return List.of();
        }

        if (persistentEntity.hasCompositeIdentity()) {
            return fetchCompositeIdentityCollection(entities, persistentEntity, association, mappedBy);
        }

        var idProperty = (BeanProperty<Object, Object>) persistentEntity.getIdentity().getProperty();
        List<Object> parentIds = new ArrayList<>(entities.size());
        for (Object entity : entities) {
            Object idValue = idProperty.get(entity);
            if (idValue != null) {
                parentIds.add(entityMapper.toFilterValue(idValue));
            }
        }
        if (parentIds.isEmpty()) {
            return List.of();
        }

        Class<?> associatedType = association.getAssociatedEntity().getIntrospection().getBeanType();
        NitriteCollection assocCollection = collectionFactory.apply(associatedType);
        RuntimePersistentEntity<?> associatedEntity = association.getAssociatedEntity();
        RuntimePersistentProperty<?> backProp = associatedEntity.getPropertyByName(mappedBy);
        if (backProp == null) {
            return List.of();
        }

        String finalBackFieldName = associatedEntity.getIdentity().equals(backProp) ? "id" : backProp.getPersistedName();

        Filter filter = backReferenceFilter(finalBackFieldName, parentIds);
        List<Object> fetchedChildren = new ArrayList<>();
        helper.logFind(assocCollection.getName(), filter);
        Map<Object, List<Object>> resultsByParentId = groupByParentId(
            assocCollection.find(filter), finalBackFieldName, associatedType, fetchedChildren);

        var beanProperty = (BeanProperty<Object, Object>) association.getProperty();
        for (Object entity : entities) {
            Object parentId = idProperty.get(entity);
            if (parentId != null) {
                List<Object> children = resultsByParentId.getOrDefault(entityMapper.toFilterValue(parentId), new ArrayList<>());
                beanProperty.set(entity, conversionService.convert(children, beanProperty.asArgument()).orElse(null));
            }
        }
        return fetchedChildren;
    }

    /**
     * A MANY_TO_MANY back-reference is a collection in the document; both arms handle that,
     * because EqualsFilter and InFilter each fall through to element containment for an
     * Iterable field, mirroring the index path, which treats arrays element-wise.
     */
    private static Filter backReferenceFilter(String backFieldName, List<Object> parentIds) {
        if (parentIds.size() == 1) {
            return NitriteFilterUtils.eq(backFieldName, parentIds.getFirst());
        }
        Comparable<?>[] comparableIds = parentIds.stream()
            .map(id -> id instanceof Comparable<?> c ? c : id.toString())
            .toArray(Comparable<?>[]::new);
        return NitriteFilterUtils.in(backFieldName, comparableIds);
    }

    /**
     * Maps each fetched child under every parent id its back-reference names, collecting the
     * children into {@code fetchedChildren} as it goes.
     */
    private Map<Object, List<Object>> groupByParentId(Iterable<Document> docs, String backFieldName,
                                                      Class<?> associatedType, List<Object> fetchedChildren) {
        Map<Object, List<Object>> resultsByParentId = new HashMap<>();
        for (Document doc : docs) {
            Object backRefValue = doc.get(backFieldName);
            if (backRefValue != null) {
                Object assocEntity = entityMapper.fromDocument(doc, associatedType);
                fetchedChildren.add(assocEntity);
                Iterable<?> parents = backRefValue instanceof Collection<?> collection ? collection : List.of(backRefValue);
                for (Object parentId : parents) {
                    resultsByParentId
                        .computeIfAbsent(entityMapper.toFilterValue(parentId), k -> new ArrayList<>())
                        .add(assocEntity);
                }
            }
        }
        return resultsByParentId;
    }

    @SuppressWarnings("unchecked")
    private List<Object> fetchCompositeIdentityCollection(
        List<?> entities,
        RuntimePersistentEntity<?> persistentEntity,
        RuntimeAssociation<?> association,
        String mappedBy) {
        Class<?> associatedType = association.getAssociatedEntity().getIntrospection().getBeanType();
        NitriteCollection assocCollection = collectionFactory.apply(associatedType);
        List<CompositeJoinColumn> joinColumns = entityMapper.getCompositeJoinColumns(associatedType, mappedBy);
        if (joinColumns.isEmpty()) {
            return List.of();
        }

        RuntimePersistentEntity<?> associatedEntity = association.getAssociatedEntity();
        var beanProperty = (BeanProperty<Object, Object>) association.getProperty();
        List<Object> fetchedChildren = new ArrayList<>();
        Map<CompositeJoinColumn, BeanProperty<Object, Object>> referencedProperties = new HashMap<>();
        for (CompositeJoinColumn joinColumn : joinColumns) {
            RuntimePersistentProperty<?> referenced = entityMapper.findPropertyByNameOrPersistedName(
                persistentEntity, joinColumn.referencedProperty());
            if (referenced != null) {
                referencedProperties.put(joinColumn, (BeanProperty<Object, Object>) referenced.getProperty());
            }
        }

        for (Object entity : entities) {
            Filter filter = compositeParentFilter(joinColumns, column -> {
                BeanProperty<Object, Object> referenced = referencedProperties.get(column);
                return referenced == null ? null : referenced.get(entity);
            }, associatedEntity);
            if (filter == null) {
                // Matches the single-identity path: a parent with no identity to match on keeps
                // whatever the property already holds rather than being handed a foreign type.
                continue;
            }
            List<Object> children = new ArrayList<>();
            helper.logFind(assocCollection.getName(), filter);
            for (Document doc : assocCollection.find(filter)) {
                Object child = entityMapper.fromDocument(doc, associatedType);
                children.add(child);
                fetchedChildren.add(child);
            }
            beanProperty.set(entity, conversionService.convert(children, beanProperty.asArgument()).orElse(null));
        }
        return fetchedChildren;
    }

    /**
     * @return the filter selecting the children of one composite-identity parent, or {@code null}
     *         when the parent lacks part of its identity
     */
    private @Nullable Filter compositeParentFilter(List<CompositeJoinColumn> joinColumns,
                                                   Function<CompositeJoinColumn, @Nullable Object> referencedValue,
                                                   RuntimePersistentEntity<?> associatedEntity) {
        List<Filter> filters = new ArrayList<>(joinColumns.size());
        for (CompositeJoinColumn joinColumn : joinColumns) {
            Object value = referencedValue.apply(joinColumn);
            if (value == null) {
                return null;
            }
            filters.add(entityMapper.eqWithNumericCoercion(
                associatedEntity,
                joinColumn.localName(),
                entityMapper.toFilterValue(value),
                joinColumn.localName()));
        }
        return filters.size() == 1
            ? filters.getFirst()
            : Filter.and(filters.toArray(new Filter[0]));
    }

    private static Map<String, List<String>> splitPaths(List<String> paths) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (String path : paths) {
            int dot = path.indexOf('.');
            if (dot == -1) {
                result.computeIfAbsent(path, k -> new ArrayList<>());
            } else {
                result.computeIfAbsent(path.substring(0, dot), k -> new ArrayList<>())
                      .add(path.substring(dot + 1));
            }
        }
        return result;
    }
}
