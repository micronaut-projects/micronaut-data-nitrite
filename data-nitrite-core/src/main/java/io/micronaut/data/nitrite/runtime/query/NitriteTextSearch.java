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
import io.micronaut.data.annotation.search.SearchWeight;
import io.micronaut.data.model.PersistentProperty;
import io.micronaut.data.model.runtime.RuntimePersistentEntity;
import io.micronaut.data.model.search.MatchMode;
import io.micronaut.data.model.search.SearchCapability;
import io.micronaut.data.model.search.SearchQueryParser;
import io.micronaut.data.model.search.SearchTerm;
import io.micronaut.data.model.search.TextSearchSupport;
import io.micronaut.data.model.search.UnsupportedSearchFeatureException;
import org.dizitart.no2.collection.Document;
import org.dizitart.no2.filters.Filter;
import org.dizitart.no2.index.fulltext.EnglishTextTokenizer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import static org.dizitart.no2.common.util.StringUtils.stringTokenizer;
import static org.dizitart.no2.filters.FluentFilter.where;

/**
 * Binds portable text queries to Nitrite's text indexes and checks the matching words and phrases.
 *
 * @since 5.3.0
 */
@Internal
public final class NitriteTextSearch {
    private static final Set<String> STOP_WORDS = new EnglishTextTokenizer().stopWords();

    private final List<Group> groups;
    private final List<Term> scoreTerms;

    /**
     * Parses the text once for filtering or ranking.
     *
     * @param query The text query
     * @param mode The match mode
     */
    public NitriteTextSearch(@Nullable String query, MatchMode mode) {
        if (mode == MatchMode.NATIVE) {
            throw new UnsupportedOperationException("Nitrite does not support native full-text query syntax.");
        }
        if (mode == MatchMode.FUZZY) {
            throw new UnsupportedSearchFeatureException(SearchCapability.FUZZY, "Nitrite");
        }
        this.groups = SearchQueryParser.parse(query).stream().map(group -> group(group, mode)).toList();
        this.scoreTerms = groups.stream().flatMap(group -> group.positive().stream()).distinct().toList();
    }

    /**
     * Builds a filter using an indexed word or prefix to narrow each alternative when possible.
     *
     * @param fields The persisted search fields
     * @param indexedFields The fields with a text index
     * @return The Nitrite filter
     */
    public Filter filter(List<String> fields, Set<String> indexedFields) {
        List<Group> searchable = groups.stream().filter(group -> !group.positive().isEmpty()).toList();
        if (!indexedFields.containsAll(fields) || searchable.stream().anyMatch(group -> group.indexTerms().isEmpty())) {
            return pair -> searchable.stream().anyMatch(group -> group.matches(pair.getSecond(), fields));
        }
        List<Filter> alternatives = new ArrayList<>();
        for (Group group : searchable) {
            Filter matches = pair -> group.matches(pair.getSecond(), fields);
            for (Term term : group.indexTerms()) {
                String indexWord = Objects.requireNonNull(term.indexWord());
                for (String field : fields) {
                    alternatives.add(Filter.and(where(field).text(indexWord), matches));
                }
            }
        }
        if (alternatives.isEmpty()) {
            return pair -> false;
        }
        return alternatives.size() == 1 ? alternatives.getFirst() : Filter.or(alternatives.toArray(Filter[]::new));
    }

    /**
     * Ranks matched terms using the weights of the queried fields.
     *
     * @param document The matching document
     * @param entity The entity mapping
     * @param fields The persisted fields to score, or an empty list for all search fields
     * @return The weighted score
     */
    public double score(Document document, RuntimePersistentEntity<?> entity, List<String> fields) {
        double score = 0;
        for (PersistentProperty property : TextSearchSupport.searchFields(entity)) {
            String field = property.getPersistedName();
            if (!fields.isEmpty() && !fields.contains(field)) {
                continue;
            }
            List<String> value = words(document.get(field));
            long matches = scoreTerms.stream().filter(term -> term.matches(value)).count();
            SearchWeight weight = TextSearchSupport.searchFieldWeight(property.getAnnotationMetadata());
            score += matches * (weight == null ? SearchWeight.MEDIUM.numericWeight() : weight.numericWeight());
        }
        return score;
    }

    private static Group group(List<SearchTerm> terms, MatchMode mode) {
        List<Term> positive = terms.stream().filter(term -> !term.negated())
            .map(term -> new Term(words(term.text()), mode == MatchMode.PREFIX))
            .filter(term -> !term.words().isEmpty()).toList();
        if (mode == MatchMode.PHRASE && !positive.isEmpty()) {
            positive = List.of(new Term(positive.stream().flatMap(term -> term.words().stream()).toList(), false));
        }
        List<Term> negative = terms.stream().filter(SearchTerm::negated)
            .map(term -> new Term(words(term.text()), false)).filter(term -> !term.words().isEmpty()).toList();
        return new Group(positive, negative, mode != MatchMode.ANY);
    }

    private static List<String> words(@Nullable Object value) {
        if (!(value instanceof String text)) {
            return List.of();
        }
        var tokenizer = stringTokenizer(text);
        List<String> words = new ArrayList<>();
        while (tokenizer.hasMoreTokens()) {
            words.add(tokenizer.nextToken().toLowerCase(Locale.getDefault()));
        }
        return words;
    }

    private record Group(List<Term> positive, List<Term> negative, boolean all) {
        List<Term> indexTerms() {
            if (all) {
                return positive.stream().filter(term -> term.indexWord() != null).limit(1).toList();
            }
            return positive.stream().allMatch(term -> term.indexWord() != null) ? positive : List.of();
        }

        boolean matches(Document document, List<String> fields) {
            List<List<String>> values = fields.stream().map(field -> words(document.get(field))).toList();
            boolean include = all
                ? positive.stream().allMatch(term -> values.stream().anyMatch(term::matches))
                : positive.stream().anyMatch(term -> values.stream().anyMatch(term::matches));
            return include && negative.stream().noneMatch(term -> values.stream().anyMatch(term::matches));
        }
    }

    private record Term(List<String> words, boolean prefix) {
        @Nullable String indexWord() {
            for (String word : words) {
                if (prefix ? STOP_WORDS.stream().noneMatch(stopWord -> stopWord.startsWith(word)) : !STOP_WORDS.contains(word)) {
                    return prefix ? word + "*" : word;
                }
            }
            return null;
        }

        boolean matches(List<String> value) {
            for (int start = 0; start <= value.size() - words.size(); start++) {
                int index = 0;
                while (index < words.size() && matchesWord(value.get(start + index), words.get(index))) {
                    index++;
                }
                if (index == words.size()) {
                    return true;
                }
            }
            return false;
        }

        private boolean matchesWord(String value, String word) {
            return prefix ? value.startsWith(word) : value.equals(word);
        }
    }
}
