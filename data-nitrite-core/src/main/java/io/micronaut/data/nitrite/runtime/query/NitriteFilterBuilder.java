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
package io.micronaut.data.nitrite.runtime.query;

import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.model.runtime.RuntimePersistentEntity;
import io.micronaut.data.model.runtime.RuntimePersistentProperty;
import io.micronaut.data.model.search.MatchMode;
import io.micronaut.data.nitrite.model.query.NitriteInternalKeys;
import io.micronaut.data.nitrite.runtime.mapping.NitriteEntityMapper;
import io.micronaut.data.nitrite.runtime.query.ast.CompiledNitriteFilter;
import io.micronaut.data.nitrite.runtime.query.ast.CompiledValue;
import io.micronaut.data.nitrite.runtime.query.ast.NitriteFilterAST;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.filters.Filter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.regex.Pattern;

import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.ALL;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.AND;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.BETWEEN;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.CONCAT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.COUNT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.DISTINCT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.DIVIDE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.EMPTY;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.EQ;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.EXISTS;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.EXPR;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.GT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.GTE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.IN;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.INC;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.INTERSECTS;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.LIKE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.LIMIT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.LT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.LTE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.MUL;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.MULTIPLY;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NEAR;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NIN;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NOT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NOT_NULL;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NULL;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.OR;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.PROJECT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.REGEX;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.RIGHT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.SET;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.SEARCH;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.SKIP;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.SORT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.STR_LEN_CP;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.SUBSTR_CP;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.TEXT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.TO_DOUBLE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.TO_LOWER;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.TO_UPPER;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.WITHIN;

/**
 * Builder for Nitrite Filters from JSON-like structures.
 * <p>
 * Supports association path resolution for {@code ONE_TO_MANY} and {@code MANY_TO_MANY} relationships.
 * Association names are matched using the associated entity's class name, which correctly handles
 * both regular and irregular plural forms (for example, {@code books} → {@code book}, {@code cities} → {@code city}).
 *
 * @since 5.2.0
 */
@Internal
public final class NitriteFilterBuilder {

    /** Matches any string value, which is what every string starting with an empty prefix means. */
    private static final String EMPTY_PREFIX_REGEX = "^";

    private final NitriteEntityMapper entityMapper;
    private final ValueResolver valueResolver;
    private final SpatialFilterFactory spatialFactory;
    private final AssociationFilterResolver assocResolver;
    private final Map<String, OperatorHandler> operatorRegistry;
    private final Function<Class<?>, Set<String>> indexedSearchFields;

    /**
     * Create a new filter builder.
     *
     * @param entityMapper the entity mapper
     */
    public NitriteFilterBuilder(NitriteEntityMapper entityMapper) {
        this(entityMapper, null);
    }

    /**
     * Create a new filter builder with sub-query support.
     *
     * @param entityMapper the entity mapper
     * @param subQueryExecutor the sub-query executor for auto-join on associations
     */
    public NitriteFilterBuilder(NitriteEntityMapper entityMapper, @Nullable SubQueryExecutor subQueryExecutor) {
        this(entityMapper, subQueryExecutor, entityType -> Set.of());
    }

    /**
     * Create a filter builder that can use full-text indexes.
     *
     * @param entityMapper the entity mapper
     * @param subQueryExecutor the sub-query executor for auto-join on associations
     * @param indexedSearchFields the persisted fields with a full-text index for an entity
     */
    public NitriteFilterBuilder(NitriteEntityMapper entityMapper, @Nullable SubQueryExecutor subQueryExecutor,
                               Function<Class<?>, Set<String>> indexedSearchFields) {
        this.entityMapper = entityMapper;
        this.indexedSearchFields = indexedSearchFields;
        this.valueResolver = new ValueResolver(entityMapper);
        this.spatialFactory = new SpatialFilterFactory(entityMapper, valueResolver);
        this.assocResolver = new AssociationFilterResolver(
            entityMapper, subQueryExecutor, valueResolver,
            this::buildFieldFilter,
            this::buildOperatorFiltersForPath);
        this.operatorRegistry = buildOperatorRegistry();
    }

    /**
     * Compile a filter map into a reusable CompiledNitriteFilter.
     *
     * @param entity    the entity metadata
     * @param filterObj the filter object map
     * @return the compiled filter
     */
    public CompiledNitriteFilter compile(final RuntimePersistentEntity<?> entity, @Nullable final Map<String, Object> filterObj) {
        if (filterObj == null || filterObj.isEmpty()) {
            return new NitriteFilterAST.AllNode();
        }

        final List<NitriteFilterAST> compiledFilters = new ArrayList<>();
        for (Map.Entry<String, Object> entry : filterObj.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (key != null && (SORT.equals(key) || SET.equals(key)
                    || INC.equals(key) || MUL.equals(key)
                    || LIMIT.equals(key) || SKIP.equals(key)
                    || COUNT.equals(key) || PROJECT.equals(key) || DISTINCT.equals(key))) {
                continue;
            }
            NitriteFilterAST compiled = compileEntry(entity, key, value);
            if (compiled != null) {
                compiledFilters.add(compiled);
            }
        }

        if (compiledFilters.isEmpty()) {
            return new NitriteFilterAST.AllNode();
        }
        if (compiledFilters.size() == 1) {
            return compiledFilters.getFirst();
        }
        return new NitriteFilterAST.AndNode(compiledFilters);
    }

    private @Nullable NitriteFilterAST compileEntry(RuntimePersistentEntity<?> entity,
                                                     @Nullable String key, @Nullable Object value) {
        if (key == null) {
            return null;
        }
        // A malformed logical operator is ignored, so each operator yields null unless its operand has its shape.
        return switch (key) {
            case AND -> value instanceof List<?> list ? new NitriteFilterAST.AndNode(compileChildren(entity, list)) : null;
            case OR -> value instanceof List<?> list ? new NitriteFilterAST.OrNode(compileChildren(entity, list)) : null;
            case NOT -> value instanceof Map<?, ?> map
                ? new NitriteFilterAST.NotNode((NitriteFilterAST) compile(entity, toStringObjectMap(map))) : null;
            case EXPR -> value instanceof Map<?, ?> map && map.size() == 1 ? compileExpressionEntry(entity, map) : null;
            case SEARCH -> compileSearchEntry(entity, value);
            default -> compileFieldFilter(entity, key, value);
        };
    }

    private NitriteFilterAST.SearchNode compileSearchEntry(RuntimePersistentEntity<?> entity, @Nullable Object value) {
        if (!(value instanceof Map<?, ?> map)
            || !(map.get("fields") instanceof List<?> fields)
            || fields.isEmpty()
            || fields.stream().anyMatch(field -> !(field instanceof String name) || name.isBlank())
            || !(map.get("mode") instanceof String mode)
            || map.get("query") == null) {
            throw new IllegalArgumentException("A $search clause requires non-empty fields, a query and a match mode");
        }
        List<String> fieldNames = fields.stream().map(String.class::cast).toList();
        MatchMode matchMode = MatchMode.valueOf(mode);
        return new NitriteFilterAST.SearchNode(fieldNames, () -> indexedSearchFields.apply(entity.getIntrospection().getBeanType()),
            valueResolver.compileValue(map.get("query")), matchMode);
    }

    /**
     * Binds a score expression encoded with the same operands as a text match.
     * @param entity the root entity
     * @param operand the search operand
     * @param params positional parameters
     * @param namedParameters named parameters
     * @return the document scorer
     */
    public ToDoubleFunction<Document> bindSearchScore(RuntimePersistentEntity<?> entity, Object operand,
                                                       Object[] params, Map<String, Object> namedParameters) {
        NitriteFilterAST.SearchNode match = compileSearchEntry(entity, operand);
        NitriteTextSearch search = match.bindSearch(params, namedParameters);
        return document -> search.score(document, entity, match.fields());
    }

    private List<NitriteFilterAST> compileChildren(RuntimePersistentEntity<?> entity, List<?> children) {
        return children.stream()
            .filter(Map.class::isInstance)
            .map(child -> (NitriteFilterAST) compile(entity, toStringObjectMap((Map<?, ?>) child)))
            .toList();
    }

    private @Nullable NitriteFilterAST compileExpressionEntry(RuntimePersistentEntity<?> entity, Map<?, ?> expression) {
        Map.Entry<?, ?> entry = expression.entrySet().iterator().next();
        String operator = (String) entry.getKey();
        if (entry.getValue() instanceof List<?> operands && operands.size() == 2) {
            return new NitriteFilterAST.ExprNode(
                operator, compileExprValue(entity, operands.getFirst()), compileExprValue(entity, operands.get(1)));
        }
        return null;
    }

    /**
     * Compiles a computed {@code ORDER BY} key into the same value tree a {@code $expr} predicate
     * compiles to, so a sort over an expression is evaluated by the one evaluator rather than a
     * second one written for ordering.
     *
     * @param entity the root entity
     * @param node the {@code $expr} operand tree
     * @return the compiled value tree
     */
    public NitriteFilterAST.ExprValueNode compileSortExpression(RuntimePersistentEntity<?> entity, Object node) {
        return compileExprValue(entity, node);
    }

    /**
     * Compile a {@code $expr} value tree node: a field reference ({@code "$fieldName"}),
     * a computed operator, or a literal/bound-parameter value.
     */
    @SuppressWarnings("unchecked")
    private NitriteFilterAST.ExprValueNode compileExprValue(RuntimePersistentEntity<?> entity, Object node) {
        if (node instanceof String s && s.startsWith("$") && !isPlaceholder(s)) {
            return new NitriteFilterAST.ExprValueNode.FieldRef(normalizeExprField(entity, s.substring(1)));
        }
        if (node instanceof List<?> list) {
            return new NitriteFilterAST.ExprValueNode.ListValue(list.stream()
                .map(item -> compileExprValue(entity, item))
                .toList());
        }
        if (node instanceof Map<?, ?> m && m.size() == 1) {
            Map.Entry<?, ?> entry = m.entrySet().iterator().next();
            NitriteFilterAST.ExprValueNode computed = compileExprOperator(entity, entry.getKey(), entry.getValue());
            if (computed != null) {
                return computed;
            }
        }
        return new NitriteFilterAST.ExprValueNode.Literal(valueResolver.compileValue(node));
    }

    private NitriteFilterAST.@Nullable ExprValueNode compileExprOperator(RuntimePersistentEntity<?> entity, Object operator, Object operand) {
        if (STR_LEN_CP.equals(operator)) {
            return new NitriteFilterAST.ExprValueNode.StrLen(compileExprValue(entity, operand));
        }
        if (TO_LOWER.equals(operator)) {
            return new NitriteFilterAST.ExprValueNode.ToLower(compileExprValue(entity, operand));
        }
        if (TO_UPPER.equals(operator)) {
            return new NitriteFilterAST.ExprValueNode.ToUpper(compileExprValue(entity, operand));
        }
        if (TO_DOUBLE.equals(operator)) {
            return new NitriteFilterAST.ExprValueNode.ToDouble(compileExprValue(entity, operand));
        }
        return operand instanceof List<?> operands ? compileExprListOperator(entity, operator, operands) : null;
    }

    private NitriteFilterAST.@Nullable ExprValueNode compileExprListOperator(RuntimePersistentEntity<?> entity, Object operator, List<?> operands) {
        if (MULTIPLY.equals(operator)) {
            return new NitriteFilterAST.ExprValueNode.Multiply(compileExprValues(entity, operands));
        }
        if (CONCAT.equals(operator)) {
            return new NitriteFilterAST.ExprValueNode.Concat(compileExprValues(entity, operands));
        }
        if (SUBSTR_CP.equals(operator) && operands.size() == 3) {
            return new NitriteFilterAST.ExprValueNode.Substr(
                compileExprValue(entity, operands.getFirst()),
                compileExprValue(entity, operands.get(1)),
                compileExprValue(entity, operands.get(2)));
        }
        if (RIGHT.equals(operator) && operands.size() == 2) {
            return new NitriteFilterAST.ExprValueNode.Right(
                compileExprValue(entity, operands.getFirst()),
                compileExprValue(entity, operands.get(1)));
        }
        if (DIVIDE.equals(operator) && operands.size() == 2) {
            return new NitriteFilterAST.ExprValueNode.Divide(
                compileExprValue(entity, operands.getFirst()),
                compileExprValue(entity, operands.get(1)));
        }
        return null;
    }

    private List<NitriteFilterAST.ExprValueNode> compileExprValues(RuntimePersistentEntity<?> entity, List<?> operands) {
        return operands.stream()
            .map(operand -> compileExprValue(entity, operand))
            .toList();
    }

    private String normalizeExprField(RuntimePersistentEntity<?> entity, String field) {
        PathResolver.PathResolution resolution = PathResolver.resolve(entity, field);
        if (!resolution.isReference()) {
            return entityMapper.normalizeFieldName(field, entity);
        }
        return resolution.persistedField();
    }

    private NitriteFilterAST compileFieldFilter(
            final RuntimePersistentEntity<?> entity,
            final String rawField,
            @Nullable final Object rawValue) {

        PathResolver.PathResolution resolution = PathResolver.resolve(entity, rawField);
        String persistedName = compiledFieldName(entity, rawField, resolution);

        final Map<String, Object> operators;
        final Map<String, CompiledValue> operatorValues = new LinkedHashMap<>();
        boolean isOperatorMap = false;
        if (rawValue instanceof Map<?, ?> m && !isPlaceholder(rawValue)) {
            isOperatorMap = true;
            operators = toStringObjectMap(m);
            for (Map.Entry<String, Object> entry : operators.entrySet()) {
                operatorValues.put(entry.getKey(), valueResolver.compileValue(entry.getValue()));
            }
        } else {
            operators = Collections.singletonMap(EQ, rawValue);
            operatorValues.put(EQ, valueResolver.compileValue(rawValue));
        }

        if (resolution.isReference() || rawField.contains(".")) {
            return new NitriteFilterAST.AssociationFieldNode(
                this::buildAssociationOrNestedField, entity, rawField, persistedName, operators);
        }
        if (!isOperatorMap) {
            CompiledValue eqValue = operatorValues.get(EQ);
            if (eqValue == null) {
                eqValue = new CompiledValue.Literal(null);
            }
            return new NitriteFilterAST.SimpleEqualityNode(this::prepareFilterValue, this::buildOperatorFilter, entity, persistedName, rawField, eqValue);
        }
        List<NitriteFilterAST.OperatorBinding> bindings = new ArrayList<>(operatorValues.size());
        for (Map.Entry<String, CompiledValue> entry : operatorValues.entrySet()) {
            bindings.add(new NitriteFilterAST.OperatorBinding(entry.getKey(), entry.getValue()));
        }
        return new NitriteFilterAST.SimpleOperatorNode(this::prepareFilterValue, this::buildOperatorFilter, entity, persistedName, rawField, bindings);
    }

    /**
     * Identity fields need the entity-mapper normalization (e.g. "id" → Nitrite's internal name);
     * every other field keeps its resolved persisted name.
     */
    private String compiledFieldName(RuntimePersistentEntity<?> entity, String rawField, PathResolver.PathResolution resolution) {
        if (resolution.isReference() || entity == null) {
            return resolution.persistedField();
        }
        try {
            RuntimePersistentProperty<?> identity = entity.getIdentity();
            if (identity != null && (identity.getName().equals(rawField)
                    || identity.getPersistedName().equals(rawField)
                    || "id".equals(rawField) || "_id".equals(rawField))) {
                return entityMapper.normalizeFieldName(rawField, entity);
            }
        } catch (IllegalStateException _) {
            // Entity metadata may not expose an identity property for all mappings.
        }
        return resolution.persistedField();
    }

    /**
     * Prepare a value for filtering.
     *
     * @param persistedName the persisted field name
     * @param value the raw value
     * @return the normalized value used for Nitrite filtering
     */
    public @Nullable Object prepareFilterValue(String persistedName, @Nullable Object value) {
        return entityMapper.toNitriteFilterValue(
            valueResolver.preConvertForFilter(valueResolver.maybeCoerceUuid(persistedName, value)));
    }

    /**
     * Build a Nitrite filter from a map structure.
     *
     * @param entity the entity metadata
     * @param filterObj the filter object
     * @param params positional parameters
     * @param namedParameters named parameters
     * @return the bound Nitrite filter
     */
    public Filter buildFilterFromJson(
            final RuntimePersistentEntity<?> entity,
            final Map<String, Object> filterObj,
            final Object[] params,
            final Map<String, Object> namedParameters) {
        return compile(entity, filterObj).bind(params, namedParameters);
    }

    /**
     * Build a filter for a field with operators.
     *
     * @param entity the entity metadata
     * @param rawField the raw field name
     * @param operators the operators to apply
     * @param params positional parameters
     * @param namedParameters named parameters
     * @return the Nitrite filter for the field
     */
    public @Nullable Filter buildFieldFilter(
            final RuntimePersistentEntity<?> entity,
            final String rawField,
            final Map<String, Object> operators,
            final Object[] params,
            final Map<String, Object> namedParameters) {

        String persistedName = rawField;
        if (entity != null) {
            RuntimePersistentProperty<?> identity = entity.getIdentity();
            if (identity.getName().equals(rawField)
                    || identity.getPersistedName().equals(rawField)
                    || "id".equals(rawField)
                    || "_id".equals(rawField)) {
                persistedName = entityMapper.normalizeFieldName(rawField, entity);
            } else {
                RuntimePersistentProperty<?> prop = entity.getPropertyByName(rawField);
                if (prop != null) {
                    persistedName = prop.getPersistedName();
                }
            }
        }
        return buildAssociationOrNestedField(entity, rawField, persistedName, operators, params, namedParameters);
    }

    private @Nullable Filter buildAssociationOrNestedField(
            final RuntimePersistentEntity<?> entity,
            final String rawField,
            final String persistedName,
            final Map<String, Object> operators,
            final Object[] params,
            final Map<String, Object> namedParameters) {

        Filter assocFilter = assocResolver.buildAssociationFilter(entity, rawField, operators, params, namedParameters);
        if (assocFilter != null) {
            return assocFilter;
        }
        if (rawField.contains(".")) {
            return assocResolver.buildNestedFilter(entity, rawField, operators, params, namedParameters);
        }
        return buildOperatorFiltersForPath(entity, persistedName, operators, params, namedParameters);
    }

    /**
     * Builds a Nitrite filter for a specific operator and field on the given entity.
     * @param entity the runtime persistent entity being queried
     * @param field the persisted name of the field
     * @param op the operator string (e.g., "$eq", "$in")
     * @param finalValue the prepared value to compare against
     * @param params the positional parameters array
     * @param namedParameters the named parameters map
     * @return the constructed Nitrite Filter for the operator
     */
    public @Nullable Filter buildOperatorFilter(
            final RuntimePersistentEntity<?> entity,
            final String field,
            final String op,
            final @Nullable Object finalValue,
            final Object[] params,
            final Map<String, Object> namedParameters) {
        OperatorHandler handler = operatorRegistry.get(op);
        return handler != null
            ? handler.build(entity, field, finalValue, params, namedParameters)
            : NitriteFilterUtils.eq(field, finalValue);
    }

    private Map<String, OperatorHandler> buildOperatorRegistry() {
        Map<String, OperatorHandler> r = new LinkedHashMap<>();
        r.put(EQ,  (e, f, v, p, n) -> entityMapper.eqWithNumericCoercion(e, f, v, f));
        r.put(NE,  (e, f, v, p, n) -> v == null ? NitriteFilterUtils.isNotNullFilter(f) : NitriteFilterUtils.notEq(f, v));
        r.put(GT,  (e, f, v, p, n) -> buildRangeFilter(e, f, GT, v));
        r.put(GTE, (e, f, v, p, n) -> buildRangeFilter(e, f, GTE, v));
        r.put(LT,  (e, f, v, p, n) -> buildRangeFilter(e, f, LT, v));
        r.put(LTE, (e, f, v, p, n) -> buildRangeFilter(e, f, LTE, v));
        r.put(IN, this::buildInFilter);
        r.put(NIN, this::buildNotInFilter);
        r.put(NULL,    (e, f, v, p, n) -> Boolean.TRUE.equals(v) ? NitriteFilterUtils.isNullFilter(f) : NitriteFilterUtils.isNotNullFilter(f));
        r.put(NOT_NULL, (e, f, v, p, n) -> Boolean.TRUE.equals(v) ? NitriteFilterUtils.isNotNullFilter(f) : NitriteFilterUtils.isNullFilter(f));
        r.put(BETWEEN, this::buildBetweenOperatorFilter);
        r.put(REGEX, this::buildRegexOperatorFilter);
        r.put(LIKE, (e, f, v, p, n) -> buildLikeOperatorFilter(f, v, p, n));
        r.put(NOT, this::buildNotOperatorFilter);
        r.put(EXISTS, (e, f, v, p, n) -> Boolean.TRUE.equals(v)
            ? NitriteFilterUtils.exists(f) : NitriteFilterUtils.exists(f).not());
        r.put(EMPTY, (e, f, v, p, n) -> Boolean.TRUE.equals(v)
            ? Filter.or(NitriteFilterUtils.eq(f, ""), NitriteFilterUtils.isNullFilter(f))
            : Filter.and(NitriteFilterUtils.notEq(f, ""), NitriteFilterUtils.isNotNullFilter(f)));
        r.put(TEXT,       (e, f, v, p, n) -> NitriteFilterUtils.text(f, v != null ? v.toString() : ""));
        r.put(ALL, (e, f, v, p, n) -> buildArrayContainsFilter(f, v, p, n));
        r.put(NEAR,       (e, f, v, p, n) -> spatialFactory.buildNearFilter(f, v, p, n));
        r.put(WITHIN,     (e, f, v, p, n) -> spatialFactory.createSpatialFilter(f, v, "within"));
        r.put(INTERSECTS, (e, f, v, p, n) -> spatialFactory.createSpatialFilter(f, v, "intersects"));
        return Collections.unmodifiableMap(r);
    }

    private Filter buildBetweenOperatorFilter(RuntimePersistentEntity<?> entity, String field, @Nullable Object value,
                                              Object[] params, Map<String, Object> namedParameters) {
        if (value instanceof List<?> list && list.size() == 2) {
            Object v1 = entityMapper.toFilterValue(valueResolver.preConvertForFilter(valueResolver.resolveValue(list.getFirst(), params, namedParameters)));
            Object v2 = entityMapper.toFilterValue(valueResolver.preConvertForFilter(valueResolver.resolveValue(list.get(1), params, namedParameters)));
            return buildBetweenFilter(entity, field, v1, v2);
        }
        throw malformedOperand(BETWEEN, field, "expected a two-element range, got " + value);
    }

    private Filter buildRegexOperatorFilter(RuntimePersistentEntity<?> entity, String field, @Nullable Object value,
                                            Object[] params, Map<String, Object> namedParameters) {
        if (value instanceof Map<?, ?> map && map.containsKey(NitriteInternalKeys.RANGE_PREFIX)) {
            return buildPrefixRangeFilter(entity, field, map.get(NitriteInternalKeys.RANGE_PREFIX), params, namedParameters);
        }
        return NitriteFilterUtils.regex(field, resolveRegexValue(value, params, namedParameters));
    }

    private Filter buildLikeOperatorFilter(String field, @Nullable Object value, Object[] params, Map<String, Object> namedParameters) {
        Object resolved = valueResolver.resolveValue(value, params, namedParameters);
        return NitriteFilterUtils.regex(field, resolved != null ? PatternConverter.convertLikeToRegex(resolved.toString()) : "");
    }

    private Filter buildNotOperatorFilter(RuntimePersistentEntity<?> entity, String field, @Nullable Object value,
                                          Object[] params, Map<String, Object> namedParameters) {
        if (!(value instanceof Map<?, ?> m)) {
            throw malformedOperand(NOT, field, "expected a nested operator object, got " + value);
        }
        Filter filter = buildFieldFilter(entity, field, toStringObjectMap(m), params, namedParameters);
        if (filter == null) {
            throw malformedOperand(NOT, field, "nested operator object produced no filter: " + value);
        }
        return filter.not();
    }

    private String resolveRegexValue(@Nullable Object value, Object[] params, Map<String, Object> namedParameters) {
        if (value instanceof Map<?, ?> map && map.containsKey(NitriteInternalKeys.REGEX_PATTERN)) {
            return regexDescriptorPattern(map, params, namedParameters);
        }
        if (value instanceof Map<?, ?> map && map.containsKey(NitriteInternalKeys.LIKE_PATTERN)) {
            return likeDescriptorPattern(map, params, namedParameters);
        }
        return PatternConverter.resolveRegexPattern(valueResolver.resolveValue(value, params, namedParameters));
    }

    private String regexDescriptorPattern(Map<?, ?> descriptor, Object[] params, Map<String, Object> namedParameters) {
        Object resolvedPattern = valueResolver.resolveValue(descriptor.get(NitriteInternalKeys.REGEX_PATTERN), params, namedParameters);
        String prefix = Boolean.TRUE.equals(descriptor.get(NitriteInternalKeys.REGEX_STARTS_WITH)) ? "^" : ".*";
        String suffix = Boolean.TRUE.equals(descriptor.get(NitriteInternalKeys.REGEX_ENDS_WITH)) ? "$" : ".*";
        String ignoreCase = Boolean.TRUE.equals(descriptor.get(NitriteInternalKeys.REGEX_IGNORE_CASE)) ? "(?i)" : "";
        return ignoreCase + prefix + Pattern.quote(resolvedPattern != null ? resolvedPattern.toString() : "") + suffix;
    }

    private String likeDescriptorPattern(Map<?, ?> descriptor, Object[] params, Map<String, Object> namedParameters) {
        Object resolvedPattern = valueResolver.resolveValue(descriptor.get(NitriteInternalKeys.LIKE_PATTERN), params, namedParameters);
        Character escape = resolveLikeEscape(descriptor.get(NitriteInternalKeys.LIKE_ESCAPE), params, namedParameters);
        String regex = resolvedPattern != null ? PatternConverter.convertLikeToRegex(resolvedPattern.toString(), escape) : "";
        return Boolean.TRUE.equals(descriptor.get(NitriteInternalKeys.LIKE_IGNORE_CASE)) ? "(?i)" + regex : regex;
    }

    private @Nullable Character resolveLikeEscape(@Nullable Object value, Object[] params, Map<String, Object> namedParameters) {
        Object resolved = valueResolver.resolveValue(value, params, namedParameters);
        if (resolved instanceof Character character) {
            return character;
        }
        if (resolved instanceof CharSequence sequence && !sequence.isEmpty()) {
            return sequence.charAt(0);
        }
        return null;
    }

    private Filter buildInFilter(RuntimePersistentEntity<?> entity, String field, @Nullable Object finalValue, Object[] params, Map<String, Object> namedParameters) {
        if (finalValue == null) {
            return none();
        }
        List<Comparable<?>> values = coerceCollectionValues(entity, field, valueResolver.resolveCollection(finalValue, params, namedParameters));
        boolean hasNull = values.contains(null);
        Comparable<?>[] nonNullArray = values.stream().filter(Objects::nonNull).toArray(Comparable[]::new);
        Filter inFilter = nonNullArray.length == 0 ? none() : NitriteFilterUtils.in(field, nonNullArray);
        return hasNull ? Filter.or(inFilter, NitriteFilterUtils.isNullFilter(field)) : inFilter;
    }

    private Filter buildArrayContainsFilter(String field, @Nullable Object finalValue, Object[] params, Map<String, Object> namedParameters) {
        if (finalValue == null) {
            return Filter.ALL;
        }
        List<Comparable<?>> values = valueResolver.resolveCollection(finalValue, params, namedParameters);
        values = values.stream().filter(Objects::nonNull).toList();
        if (values.isEmpty()) {
            return Filter.ALL;
        }
        if (values.size() == 1) {
            Comparable<?> first = values.getFirst();
            return first != null ? NitriteFilterUtils.elemMatch(field, NitriteFilterUtils.eq("$", first)) : Filter.ALL;
        }
        Filter[] filters = values.stream()
            .map(elem -> {
                if (elem == null) {
                    return Filter.ALL;
                }
                return NitriteFilterUtils.elemMatch(field, NitriteFilterUtils.eq("$", elem));
            })
            .toArray(Filter[]::new);
        return Filter.and(filters);
    }

    private Filter buildNotInFilter(RuntimePersistentEntity<?> entity, String field, @Nullable Object finalValue, Object[] params, Map<String, Object> namedParameters) {
        if (finalValue == null) {
            return Filter.ALL;
        }
        List<Comparable<?>> values = coerceCollectionValues(entity, field, valueResolver.resolveCollection(finalValue, params, namedParameters));
        boolean hasNull = values.contains(null);
        Comparable<?>[] nonNullArray = values.stream().filter(Objects::nonNull).toArray(Comparable[]::new);
        Filter notInFilter = nonNullArray.length == 0 ? Filter.ALL : NitriteFilterUtils.notIn(field, nonNullArray);
        return hasNull ? Filter.and(notInFilter, NitriteFilterUtils.isNotNullFilter(field)) : notInFilter;
    }

    private List<Comparable<?>> coerceCollectionValues(RuntimePersistentEntity<?> entity, String field, List<Comparable<?>> values) {
        if (values.isEmpty() || !isCharacterProperty(entity, field)) {
            return values;
        }
        return values.stream()
            .<Comparable<?>>map(value -> (Comparable<?>) coerceCharacter(value))
            .toList();
    }

    /**
     * Aligns an operand with the type its field is stored under, so the comparison happens between
     * two values of the same type. Nitrite's ordering filters compare with a raw
     * {@code Comparable.compareTo}, which a mismatched pair would fail rather than silently skip.
     */
    private @Nullable Object coerceValue(RuntimePersistentEntity<?> entity, String field, @Nullable Object value) {
        return isCharacterProperty(entity, field) ? coerceCharacter(value) : value;
    }

    private static @Nullable Object coerceCharacter(@Nullable Object value) {
        return value instanceof String string && string.length() == 1 ? string.charAt(0) : value;
    }

    private boolean isCharacterProperty(RuntimePersistentEntity<?> entity, String field) {
        RuntimePersistentProperty<?> property = findProperty(entity, field);
        return property != null && (property.getType() == char.class || property.getType() == Character.class);
    }

    private @Nullable RuntimePersistentProperty<?> findProperty(@Nullable RuntimePersistentEntity<?> entity, String field) {
        if (entity == null) {
            return null;
        }
        for (RuntimePersistentProperty<?> property : entity.getPersistentProperties()) {
            if (property.getName().equals(field) || property.getPersistedName().equals(field)) {
                return property;
            }
        }
        try {
            RuntimePersistentProperty<?> identity = entity.getIdentity();
            if (identity != null && (identity.getName().equals(field) || identity.getPersistedName().equals(field) || "_id".equals(field))) {
                return identity;
            }
        } catch (IllegalStateException _) {
            // Entity has no identity.
        }
        return null;
    }

    /**
     * Builds an ordering comparison as one of Nitrite's own filters rather than as a predicate
     * lambda. The distinction matters beyond style: Nitrite's query planner selects an index by
     * testing {@code filter instanceof ComparableFilter}, so a lambda can only ever drive a full
     * collection scan, while these filters carry an {@code applyOnIndex} the planner can use
     * against the indexes this module creates.
     */
    private Filter buildRangeFilter(RuntimePersistentEntity<?> entity, String field, String op, @Nullable Object value) {
        Object coerced = coerceValue(entity, field, value);
        if (coerced == null) {
            return none();
        }
        if (!(coerced instanceof Comparable<?> comparable)) {
            throw malformedOperand(op, field, "value is not comparable: " + coerced.getClass().getName());
        }
        return switch (op) {
            case GT -> NitriteFilterUtils.gt(field, comparable);
            case GTE -> NitriteFilterUtils.gte(field, comparable);
            case LT -> NitriteFilterUtils.lt(field, comparable);
            case LTE -> NitriteFilterUtils.lte(field, comparable);
            default -> throw malformedOperand(op, field, "unsupported ordering operator");
        };
    }

    /**
     * Builds a pure prefix match as an indexed range instead of {@link NitriteFilterUtils#regex}'s
     * per-document scan: {@code RegexFilter} has no {@code applyOnIndex}, so it always walks the
     * whole collection, while a lexicographic {@code GTE}/{@code LT} pair on the same (indexed)
     * field lets the query planner seek instead of scan.
     */
    private Filter buildPrefixRangeFilter(RuntimePersistentEntity<?> entity, String field, @Nullable Object rawPrefix, Object[] params, Map<String, Object> namedParameters) {
        Object resolved = valueResolver.resolveValue(rawPrefix, params, namedParameters);
        Object coerced = coerceValue(entity, field, resolved);
        if (!(coerced instanceof String prefix)) {
            throw malformedOperand(REGEX, field, "startsWith prefix must be a string: " + coerced);
        }
        if (prefix.isEmpty()) {
            // Every string starts with the empty prefix, and only a string does: a range would have
            // to compare the field against values of other types to say so. Keep the regex here.
            return NitriteFilterUtils.regex(field, EMPTY_PREFIX_REGEX);
        }
        String upperBound = prefixUpperBound(prefix);
        Filter atOrAfterPrefix = NitriteFilterUtils.gte(field, prefix);
        return upperBound == null
            ? atOrAfterPrefix
            : Filter.and(atOrAfterPrefix, NitriteFilterUtils.lt(field, upperBound));
    }

    /**
     * The exclusive upper bound of the strings starting with {@code prefix}, under the UTF-16
     * code-unit ordering {@link String#compareTo} uses: the prefix with its last character
     * incremented, carrying over any trailing {@link Character#MAX_VALUE}.
     *
     * <p>Appending {@code MAX_VALUE} would not do - it excludes a value that carries the prefix,
     * continues with {@code MAX_VALUE} and then has more characters still.
     *
     * @param prefix a non-empty prefix
     * @return the exclusive upper bound, or {@code null} when the prefix is all {@code MAX_VALUE}
     *         and every string at or after it therefore carries the prefix already
     */
    private static @Nullable String prefixUpperBound(String prefix) {
        char[] chars = prefix.toCharArray();
        int i = chars.length - 1;
        while (i >= 0 && chars[i] == Character.MAX_VALUE) {
            i--;
        }
        if (i < 0) {
            return null;
        }
        chars[i]++;
        return new String(chars, 0, i + 1);
    }

    private Filter buildBetweenFilter(RuntimePersistentEntity<?> entity, String field, @Nullable Object lower, @Nullable Object upper) {
        Object coercedLower = coerceValue(entity, field, lower);
        Object coercedUpper = coerceValue(entity, field, upper);
        if (coercedLower == null || coercedUpper == null) {
            return none();
        }
        if (!(coercedLower instanceof Comparable<?> lowerComparable)
            || !(coercedUpper instanceof Comparable<?> upperComparable)) {
            throw malformedOperand(BETWEEN, field, "range bounds are not comparable");
        }
        return NitriteFilterUtils.between(field, lowerComparable, upperComparable);
    }

    /**
     * Builds the failure raised when an operator is handed a value it cannot turn into a filter.
     *
     * <p>The alternative — returning {@link Filter#ALL} — reads as "no restriction" to Nitrite, so a
     * malformed operand would silently widen the query to every document in the collection and
     * surface as wrong data rather than as an error.
     *
     * @param operator the query operator being built
     * @param field    the persisted field path the operator applies to
     * @param detail   what was wrong with the operand
     * @return the exception to throw
     */
    private static IllegalArgumentException malformedOperand(String operator, String field, String detail) {
        return new IllegalArgumentException(
            "Cannot build Nitrite filter for operator " + operator + " on field '" + field + "': " + detail);
    }

    private @Nullable Filter buildOperatorFiltersForPath(
            final RuntimePersistentEntity<?> entity,
            final String fullPath,
            final Map<String, Object> operators,
            final Object[] params,
            final Map<String, Object> namedParameters) {

        List<Filter> fieldFilters = new ArrayList<>(operators.size());
        for (Map.Entry<String, Object> opEntry : operators.entrySet()) {
            String op = opEntry.getKey();
            Object value = valueResolver.resolveValue(opEntry.getValue(), params, namedParameters);
            Object finalValue = entityMapper.toNitriteFilterValue(
                valueResolver.preConvertForFilter(valueResolver.maybeCoerceUuid(fullPath, value)));
            Filter f = buildOperatorFilter(entity, fullPath, op, finalValue, params, namedParameters);
            if (f != null && !Filter.ALL.equals(f)) {
                fieldFilters.add(f);
            }
        }
        return fieldFilters.size() == 1 ? fieldFilters.getFirst() : Filter.and(fieldFilters.toArray(new Filter[0]));
    }

    private boolean isPlaceholder(Object value) {
        if (value instanceof String s && (s.startsWith(NitriteInternalKeys.QUERY_PARAMETER_PREFIX) || s.startsWith(":"))) {
            return true;
        }
        return value instanceof Map<?, ?> vm && vm.size() == 1
            && vm.containsKey(NitriteInternalKeys.QUERY_PARAMETER_PLACEHOLDER);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toStringObjectMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }

    /**
     * @return a filter matching nothing, for a predicate that cannot be satisfied
     */
    private static Filter none() {
        return NitriteFilterUtils.matchNone();
    }

    /**
     * Handler for a single filter operator (e.g. {@code $eq}, {@code $in}).
     * Registered at construction time; add new operators without touching the dispatch path.
     * @since 5.2.0
     */
    @Internal
    @FunctionalInterface
    public interface OperatorHandler {
        /**
         * Handles the creation of a Nitrite filter for a specific comparison operator.
         * @param entity the runtime persistent entity being queried
         * @param field the persisted name of the field
         * @param value the value to compare against
         * @param params the positional parameters array
         * @param named the named parameters map
         * @return the constructed Nitrite Filter
         */
        @Nullable Filter build(RuntimePersistentEntity<?> entity, String field, @Nullable Object value, Object[] params, Map<String, Object> named);
    }

    /**
     * Functional interface for executing sub-queries on associated entities.
     * @since 5.2.0
     */
    @Internal
    @FunctionalInterface
    public interface SubQueryExecutor {
        /**
         * Execute a sub-query on an associated entity and return matching values for a specific field.
         *
         * @param associatedEntity the associated entity metadata
         * @param filterMap the filter criteria
         * @param targetField the field to extract from matching documents (optional, defaults to identity if null)
         * @param retainDocuments whether to return complete matching documents instead of field values
         * @param params positional parameters
         * @param namedParameters named parameters
         * @return list of matching field values
         */
        List<Object> executeSubQuery(RuntimePersistentEntity<?> associatedEntity,
                                     Map<String, Object> filterMap,
                                     @Nullable String targetField,
                                     boolean retainDocuments,
                                     Object[] params,
                                     Map<String, Object> namedParameters);
    }
}
