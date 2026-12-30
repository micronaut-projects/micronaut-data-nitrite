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
package io.micronaut.data.nitrite.runtime.query.ast;

import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.data.model.runtime.RuntimePersistentEntity;
import io.micronaut.data.model.search.MatchMode;
import io.micronaut.data.nitrite.runtime.query.NitriteTextSearch;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.filters.Filter;
import org.dizitart.no2.filters.TextFilter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.EQ;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.GT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.GTE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.IN;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.LT;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.LTE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NE;
import static io.micronaut.data.nitrite.model.query.NitriteQueryOperators.NIN;

/**
 * A structured AST for Nitrite filters.
 *
 * @since 5.2.0
 */
@Internal
public sealed interface NitriteFilterAST extends CompiledNitriteFilter {

    @Override
    default Filter bind(Object[] params, Map<String, Object> namedParameters) {
        return toFilter(params, namedParameters);
    }

    /**
     * Convert this AST node to a Nitrite Filter using the provided parameters.
     *
     * @param params positional parameters
     * @param namedParameters named parameters
     * @return the Nitrite Filter
     */
    Filter toFilter(Object[] params, Map<String, Object> namedParameters);

    /**
     * Finds the text match used to score this query.
     *
     * @param filter The compiled predicate, if available
     * @return The first positive text match
     */
    static @Nullable SearchNode scoredSearch(@Nullable CompiledNitriteFilter filter) {
        List<NitriteFilterAST> children;
        if (filter instanceof SearchNode search) {
            return search;
        } else if (filter instanceof AndNode and) {
            children = and.children();
        } else if (filter instanceof OrNode or) {
            children = or.children();
        } else {
            return null;
        }
        for (NitriteFilterAST child : children) {
            SearchNode search = scoredSearch(child);
            if (search != null) {
                return search;
            }
        }
        return null;
    }

    private static Filter andFilters(List<Filter> filters) {
        if (filters.isEmpty()) {
            return Filter.ALL;
        }
        for (int i = 1; i < filters.size(); i++) {
            if (filters.get(i) instanceof TextFilter) {
                // AndFilter's constructor requires TextFilter first. NitriteFind.preserveTextSort
                // also checks that position when adding the document ID tie-breaker.
                filters.addFirst(filters.remove(i));
                break;
            }
        }
        return filters.size() == 1 ? filters.getFirst() : Filter.and(filters.toArray(Filter[]::new));
    }

    /**
     * Logical AND of multiple filters.
     *
     * @param children the child filter AST nodes
     * @since 5.2.0
     */
    @Internal
    record AndNode(List<NitriteFilterAST> children) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            List<Filter> results = new ArrayList<>(children.size());
            for (NitriteFilterAST child : children) {
                // Nitrite plans one index per conjunction. Keep text matching as a residual
                // here so a text filter cannot be grouped into an ordinary index on the same field.
                Filter f = child instanceof SearchNode search && children.size() > 1
                    ? search.toFilter(params, namedParameters, false) : child.toFilter(params, namedParameters);
                if (f != null && !f.equals(Filter.ALL)) {
                    results.add(f);
                }
            }
            return andFilters(results);
        }
    }

    /**
     * Logical OR of multiple filters.
     *
     * @param children the child filter AST nodes
     * @since 5.2.0
     */
    @Internal
    record OrNode(List<NitriteFilterAST> children) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            List<Filter> results = new ArrayList<>(children.size());
            for (NitriteFilterAST child : children) {
                Filter f = child instanceof SearchNode search && children.size() > 1
                    ? search.toFilter(params, namedParameters, false) : child.toFilter(params, namedParameters);
                if (f != null && !f.equals(Filter.ALL)) {
                    results.add(f);
                }
            }
            if (results.isEmpty()) {
                return Filter.ALL;
            }
            return results.size() == 1 ? results.getFirst() : Filter.or(results.toArray(new Filter[0]));
        }
    }

    /**
     * Logical NOT of a filter.
     *
     * @param child the child filter AST node
     * @since 5.2.0
     */
    @Internal
    record NotNode(NitriteFilterAST child) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            Filter filter = child instanceof SearchNode search
                ? search.toFilter(params, namedParameters, false) : child.toFilter(params, namedParameters);
            return filter.not();
        }
    }

    /**
     * A highly optimized node for standard property equality.
     * Bypasses all metadata lookups and dynamic strategy detection.
     *
     * @param preparer prepares the resolved value for filtering
     * @param evaluator builds the operator filter
     * @param entity the runtime persistent entity
     * @param persistedName the persisted field name
     * @param rawField the raw field name
     * @param valueExpression the compiled value expression
     * @since 5.2.0
     */
    @Internal
    record SimpleEqualityNode(
        FieldValuePreparer preparer,
        OperatorFilterEvaluator evaluator,
        RuntimePersistentEntity<?> entity,
        String persistedName,
        String rawField,
        CompiledValue valueExpression
    ) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            Object resolvedValue = valueExpression.resolve(params, namedParameters);
            Object finalValue = preparer.prepare(persistedName, resolvedValue);
            Filter f = evaluator.evaluate(entity, persistedName, EQ, finalValue, params, namedParameters);
            return f != null ? f : Filter.ALL;
        }
    }

    /**
     * A specialized node for range and other standard operators on simple fields.
     *
     * @param preparer prepares the resolved value for filtering
     * @param evaluator builds the operator filter
     * @param entity the runtime persistent entity
     * @param persistedName the persisted field name
     * @param rawField the raw field name
     * @param operators the list of operator bindings
     * @since 5.2.0
     */
    @Internal
    record SimpleOperatorNode(
        FieldValuePreparer preparer,
        OperatorFilterEvaluator evaluator,
        RuntimePersistentEntity<?> entity,
        String persistedName,
        String rawField,
        List<OperatorBinding> operators
    ) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            if (operators.size() == 1) {
                return operators.getFirst().toFilter(preparer, evaluator, entity, persistedName, params, namedParameters);
            }
            List<Filter> results = new ArrayList<>(operators.size());
            for (OperatorBinding op : operators) {
                Filter f = op.toFilter(preparer, evaluator, entity, persistedName, params, namedParameters);
                if (f != null && !f.equals(Filter.ALL)) {
                    results.add(f);
                }
            }
            return andFilters(results);
        }
    }

    /**
     * A binding for a single operator.
     *
     * @param op the operator name
     * @param valueExpression the compiled value expression
     * @since 5.2.0
     */
    @Internal
    record OperatorBinding(String op, CompiledValue valueExpression) {
        /**
         * Converts this operator binding into a functional Nitrite Filter by resolving and preparing the value.
         * @param preparer the preparer to coerce the resolved value
         * @param evaluator the evaluator to build the final operator filter
         * @param entity the runtime persistent entity being queried
         * @param persistedName the persisted name of the field
         * @param params the positional parameters array
         * @param namedParameters the named parameters map
         * @return the constructed Nitrite Filter representing this binding
         */
        public Filter toFilter(FieldValuePreparer preparer, OperatorFilterEvaluator evaluator, RuntimePersistentEntity<?> entity, String persistedName, Object[] params, Map<String, Object> namedParameters) {
            Object resolvedValue = valueExpression.resolve(params, namedParameters);
            Object finalValue = preparer.prepare(persistedName, resolvedValue);
            Filter f = evaluator.evaluate(entity, persistedName, op, finalValue, params, namedParameters);
            return f != null ? f : Filter.ALL;
        }
    }

    /**
     * Prepares a raw value for use in a filter (coercion, UUID handling, type conversion).
     * @since 5.2.0
     */
    @Internal
    @FunctionalInterface
    interface FieldValuePreparer {
        /**
         * Prepares a raw value for use in a Nitrite filter (e.g., type coercion, UUID string conversion).
         * @param field the name of the field the value belongs to
         * @param value the raw value to prepare
         * @return the prepared value ready for Nitrite filter matching
         */
        @Nullable Object prepare(String field, @Nullable Object value);
    }

    /**
     * Builds a Nitrite Filter for a single operator on a resolved field value.
     * @since 5.2.0
     */
    @Internal
    @FunctionalInterface
    interface OperatorFilterEvaluator {
        /**
         * Evaluates and builds a Nitrite filter for a specific operator on a single field.
         * @param entity the runtime persistent entity being queried
         * @param field the persisted name of the field
         * @param op the operator string (e.g., "$eq", "$gt")
         * @param value the value to compare against
         * @param params the positional parameters array
         * @param namedParameters the named parameters map
         * @return the constructed Nitrite Filter for the given operator
         */
        @Nullable Filter evaluate(RuntimePersistentEntity<?> entity, String field, String op, @Nullable Object value,
                        Object[] params, Map<String, Object> namedParameters);
    }

    /**
     * Evaluates association and nested-path fields at bind time.
     * @since 5.2.0
     */
    @Internal
    @FunctionalInterface
    interface AssociationFieldEvaluator {
        /**
         * Evaluates and builds a Nitrite filter for an association field (e.g., a joined collection).
         * @param entity the runtime persistent entity being queried
         * @param rawField the raw property path of the association
         * @param persistedName the persisted name of the association
         * @param operators the map of nested operators for this association
         * @param params the positional parameters array
         * @param namedParameters the named parameters map
         * @return the constructed Nitrite Filter for the association
         */
        @Nullable Filter evaluate(RuntimePersistentEntity<?> entity, String rawField, String persistedName,
                        Map<String, Object> operators, Object[] params, Map<String, Object> namedParameters);
    }

    /**
     * A node for association and nested-path fields (dot-notation, {@code ONE_TO_MANY}, etc.).
     * Resolution is fully deferred to bind time via the evaluator.
     *
     * @param evaluator the bind-time evaluator
     * @param entity the runtime persistent entity
     * @param rawField the raw field name
     * @param persistedName the resolved persisted field name (used as fallback when no association matches)
     * @param operators the map of operators (raw, unresolved)
     * @since 5.2.0
     */
    @Internal
    record AssociationFieldNode(
        AssociationFieldEvaluator evaluator,
        RuntimePersistentEntity<?> entity,
        String rawField,
        String persistedName,
        Map<String, Object> operators
    ) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            Filter f = evaluator.evaluate(entity, rawField, persistedName, operators, params, namedParameters);
            return f != null ? f : Filter.ALL;
        }
    }

    /**
     * A filter that matches everything.
     * @since 5.2.0
     */
    @Internal
    record AllNode() implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            return Filter.ALL;
        }
    }

    /**
     * A filter that matches nothing.
     * @since 5.2.0
     */
    @Internal
    record NoneNode() implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            return element -> false;
        }
    }

    /**
     * A portable full-text expression, evaluated over the indexed fields with the shared query grammar.
     *
     * @param fields the persisted searchable fields
     * @param indexedFields the persisted fields backed by a full-text index
     * @param query the bound query
     * @param mode the term matching mode
     * @since 5.3.0
     */
    @Internal
    record SearchNode(List<String> fields, Supplier<Set<String>> indexedFields, CompiledValue query,
                      MatchMode mode) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            return toFilter(params, namedParameters, true);
        }

        private Filter toFilter(Object[] params, Map<String, Object> namedParameters, boolean useIndex) {
            return bindSearch(params, namedParameters).filter(fields, useIndex ? indexedFields.get() : Set.of());
        }

        /**
         * Binds the query used for matching and relevance.
         *
         * @param params the positional parameters
         * @param namedParameters the named parameters
         * @return the bound text query
         */
        public NitriteTextSearch bindSearch(Object[] params, Map<String, Object> namedParameters) {
            return new NitriteTextSearch(Objects.toString(query.resolve(params, namedParameters), null), mode);
        }
    }

    /**
     * A computed-expression comparison (e.g. {@code cb.length(...)}, {@code cb.prod(...)}),
     * evaluated in application code against each candidate document since Nitrite has no
     * {@code $expr}/aggregation-expression support of its own.
     *
     * @param op the comparison operator ({@code $eq}, {@code $ne}, {@code $gt}, {@code $gte}, {@code $lt}, {@code $lte})
     * @param left the left-hand computed value
     * @param right the right-hand value to compare against
     * @since 5.2.0
     */
    @Internal
    record ExprNode(String op, ExprValueNode left, ExprValueNode right) implements NitriteFilterAST {
        @Override
        public Filter toFilter(Object[] params, Map<String, Object> namedParameters) {
            return pair -> {
                Document doc = pair.getSecond();
                Object lhs = left.evaluate(doc, params, namedParameters);
                Object rhs = right.evaluate(doc, params, namedParameters);
                return compare(op, lhs, rhs);
            };
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static boolean compare(String op, @Nullable Object lhs, @Nullable Object rhs) {
            if (IN.equals(op) || NIN.equals(op)) {
                boolean contains = rhs instanceof Iterable<?> iterable && contains(iterable, lhs);
                return IN.equals(op) == contains;
            }
            if (lhs == null || rhs == null) {
                boolean eq = Objects.equals(lhs, rhs);
                return NE.equals(op) ? !eq : EQ.equals(op) && eq;
            }
            int cmp = switch (lhs) {
                case Number ln when rhs instanceof Number rn -> Double.compare(ln.doubleValue(), rn.doubleValue());
                case Comparable lc when lhs.getClass().isInstance(rhs) -> lc.compareTo(rhs);
                default -> lhs.equals(rhs) ? 0 : 1;
            };
            return switch (op) {
                case EQ -> cmp == 0;
                case NE -> cmp != 0;
                case GT -> cmp > 0;
                case GTE -> cmp >= 0;
                case LT -> cmp < 0;
                case LTE -> cmp <= 0;
                default -> false;
            };
        }

        private static boolean contains(Iterable<?> iterable, @Nullable Object value) {
            for (Object item : iterable) {
                if (Objects.equals(item, value)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * A node in a small computed-value tree used by {@link ExprNode}, evaluated directly against a document.
     * @since 5.2.0
     */
    @Internal
    sealed interface ExprValueNode {

        /**
         * Evaluate this node against a document.
         *
         * @param doc the candidate document
         * @param params positional parameters
         * @param namedParameters named parameters
         * @return the computed value
         */
        @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters);

        private static @Nullable Integer toInt(@Nullable Object value) {
            if (value instanceof Number number) {
                return number.intValue();
            }
            if (value == null) {
                return null;
            }
            try {
                return Integer.parseInt(value.toString());
            } catch (NumberFormatException _) {
                return null;
            }
        }

        /**
         * A reference to a persisted document field.
         *
         * @param persistedName the persisted field name
         * @since 5.2.0
         */
        @Internal
        record FieldRef(String persistedName) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                return doc.get(persistedName);
            }
        }

        /**
         * A literal or bound-parameter value.
         *
         * @param value the compiled value
         * @since 5.2.0
         */
        @Internal
        record Literal(CompiledValue value) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                return value.resolve(params, namedParameters);
            }
        }

        /**
         * A list of expression values, used for computed {@code IN} comparisons.
         *
         * @param values the list element expressions
         * @since 5.2.0
         */
        @Internal
        record ListValue(List<ExprValueNode> values) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                List<Object> resolved = new ArrayList<>(values.size());
                for (ExprValueNode value : values) {
                    resolved.add(value.evaluate(doc, params, namedParameters));
                }
                return resolved;
            }
        }

        /**
         * The character length of a string value, mirroring Mongo's {@code $strLenCP}.
         *
         * @param inner the value to measure
         * @since 5.2.0
         */
        @Internal
        record StrLen(ExprValueNode inner) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                Object v = inner.evaluate(doc, params, namedParameters);
                return v == null ? null : v.toString().length();
            }
        }

        /**
         * Lowercase string conversion, mirroring Mongo's {@code $toLower}.
         *
         * @param inner the value to convert
         * @since 5.2.0
         */
        @Internal
        record ToLower(ExprValueNode inner) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                Object v = inner.evaluate(doc, params, namedParameters);
                return v == null ? null : v.toString().toLowerCase(Locale.ROOT);
            }
        }

        /**
         * Uppercase string conversion, mirroring Mongo's {@code $toUpper}.
         *
         * @param inner the value to convert
         * @since 5.2.0
         */
        @Internal
        record ToUpper(ExprValueNode inner) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                Object v = inner.evaluate(doc, params, namedParameters);
                return v == null ? null : v.toString().toUpperCase(Locale.ROOT);
            }
        }

        /**
         * The product of two or more values, mirroring Mongo's {@code $multiply}.
         *
         * @param operands the values to multiply
         * @since 5.2.0
         */
        @Internal
        record Multiply(List<ExprValueNode> operands) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                double result = 1;
                for (ExprValueNode operand : operands) {
                    Object v = operand.evaluate(doc, params, namedParameters);
                    if (!(v instanceof Number num)) {
                        return null;
                    }
                    result *= num.doubleValue();
                }
                return result;
            }
        }

        /**
         * String concatenation, mirroring Mongo's {@code $concat}.
         *
         * @param operands the values to concatenate
         * @since 5.2.0
         */
        @Internal
        record Concat(List<ExprValueNode> operands) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                StringBuilder result = new StringBuilder();
                for (ExprValueNode operand : operands) {
                    Object v = operand.evaluate(doc, params, namedParameters);
                    if (v == null) {
                        return null;
                    }
                    result.append(v);
                }
                return result.toString();
            }
        }

        /**
         * Code-point substring, mirroring Mongo's {@code $substrCP}.
         *
         * @param value the source string
         * @param start the start offset
         * @param length the length
         * @since 5.2.0
         */
        @Internal
        record Substr(ExprValueNode value, ExprValueNode start, ExprValueNode length) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                Object v = value.evaluate(doc, params, namedParameters);
                Integer startValue = toInt(start.evaluate(doc, params, namedParameters));
                Integer lengthValue = toInt(length.evaluate(doc, params, namedParameters));
                if (v == null || startValue == null || lengthValue == null) {
                    return null;
                }
                String s = v.toString();
                int codePoints = s.codePointCount(0, s.length());
                int from = Math.clamp(startValue, 0, codePoints);
                int to = Math.clamp((long) from + Math.max(0, lengthValue), from, codePoints);
                return s.substring(s.offsetByCodePoints(0, from), s.offsetByCodePoints(0, to));
            }
        }

        /**
         * Rightmost code points of a string.
         *
         * @param value the source string
         * @param length the length
         * @since 5.2.0
         */
        @Internal
        record Right(ExprValueNode value, ExprValueNode length) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                Object v = value.evaluate(doc, params, namedParameters);
                Integer lengthValue = toInt(length.evaluate(doc, params, namedParameters));
                if (v == null || lengthValue == null) {
                    return null;
                }
                String s = v.toString();
                int codePoints = s.codePointCount(0, s.length());
                int from = Math.max(0, codePoints - Math.max(0, lengthValue));
                return s.substring(s.offsetByCodePoints(0, from));
            }
        }

        /**
         * Numeric division, mirroring Mongo's {@code $divide}.
         *
         * @param left the dividend
         * @param right the divisor
         * @since 5.2.0
         */
        @Internal
        record Divide(ExprValueNode left, ExprValueNode right) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                Object lhs = left.evaluate(doc, params, namedParameters);
                Object rhs = right.evaluate(doc, params, namedParameters);
                if (!(lhs instanceof Number ln) || !(rhs instanceof Number rn) || rn.doubleValue() == 0) {
                    return null;
                }
                return ln.doubleValue() / rn.doubleValue();
            }
        }

        /**
         * Numeric conversion, mirroring Mongo's {@code $toDouble}.
         *
         * @param inner the value to convert
         * @since 5.2.0
         */
        @Internal
        record ToDouble(ExprValueNode inner) implements ExprValueNode {
            @Override
            public @Nullable Object evaluate(Document doc, Object[] params, Map<String, Object> namedParameters) {
                Object v = inner.evaluate(doc, params, namedParameters);
                if (v instanceof Number number) {
                    return number.doubleValue();
                }
                if (v == null) {
                    return null;
                }
                try {
                    return Double.parseDouble(v.toString());
                } catch (NumberFormatException _) {
                    return null;
                }
            }
        }

    }
}
