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
package io.micronaut.data.nitrite

import io.micronaut.data.model.Pageable
import io.micronaut.data.model.Sort
import io.micronaut.data.model.search.MatchMode
import io.micronaut.data.model.search.SearchCapability
import io.micronaut.data.model.search.SearchQuery
import io.micronaut.data.model.search.SearchResults
import io.micronaut.data.nitrite.operations.NitriteRepositoryOperations
import io.micronaut.data.nitrite.repository.NitriteBookSearchRepository
import io.micronaut.data.runtime.search.SearchCapabilities
import io.micronaut.data.search.tck.AbstractTextSearchSpec
import io.micronaut.data.search.tck.entities.Book
import io.micronaut.data.search.tck.repositories.BookSearchRepository

class NitriteTextSearchTckSpec extends AbstractTextSearchSpec {

    @Override
    BookSearchRepository getBookSearchRepository() {
        context.getBean(NitriteBookSearchRepository)
    }

    @Override
    Set<SearchCapability> capabilities() {
        context.getBean(SearchCapabilities).getSearchCapabilities(Book)
    }

    @Override
    boolean supportsStemming() {
        false
    }

    void "prefixes are anchored to words and exact terms do not match substrings"() {
        expect:
        bookSearchRepository.findByTitleSearchPrefix("gram").isEmpty()
        bookSearchRepository.search("gram").results().isEmpty()
    }

    void "relevance orders the full hit set before paging"() {
        when:
        def first = bookSearchRepository.search(SearchQuery.of("programming"), Pageable.from(0, 1))
        def second = bookSearchRepository.search(SearchQuery.of("programming"), Pageable.from(1, 1))

        then:
        first.results()*.entity()*.title == ["The Rust Programming Language"]
        second.results()*.entity()*.title == ["Programming Kotlin"]
        first.totalHits() == 2
        second.totalHits() == 2
    }

    void "sorting on the searched field orders documents by their field value"() {
        given:
        def query = SearchQuery.builder("programming").fields("title").build()

        expect:
        bookSearchRepository.search(query, Pageable.from(0, 2, Sort.of(Sort.Order.asc("title"))))
            .results()*.entity()*.title == ["Programming Kotlin", "The Rust Programming Language"]
        bookSearchRepository.search(query, Pageable.from(0, 2, Sort.of(Sort.Order.desc("title"))))
            .results()*.entity()*.title == ["The Rust Programming Language", "Programming Kotlin"]
    }

    void "derived conjunction ranks matching books before paging"() {
        when:
        def first = bookSearchRepository.searchByPagesGreaterThanAndSearch(300, "programming", Pageable.from(0, 1))
        def second = bookSearchRepository.searchByPagesGreaterThanAndSearch(300, "programming", Pageable.from(1, 1))
        def restricted = bookSearchRepository.searchByPagesGreaterThanAndSearch(500, "programming", Pageable.from(0, 10))

        then:
        first.results()*.entity()*.title == ["The Rust Programming Language"]
        second.results()*.entity()*.title == ["Programming Kotlin"]
        first.results()[0].score().value() > second.results()[0].score().value()
        first.totalHits() == 2
        second.totalHits() == 2
        restricted.results()*.entity()*.title == ["The Rust Programming Language"]
        restricted.totalHits() == 1
    }

    void "derived disjunction ranks text matches ahead of an author-only match"() {
        when:
        def result = bookSearchRepository.searchByAuthorOrSearch("Goetz", "programming", Pageable.from(0, 10))

        then:
        result.results()*.entity()*.title ==
            ["The Rust Programming Language", "Programming Kotlin", "Java Concurrency in Practice"]
        def scores = result.results()*.score()*.value()
        scores[0] > scores[1]
        scores[1] > scores[2]
        scores[2] == 0
        result.totalHits() == 3
    }

    void "native text queries fall back to scoring the bound term"() {
        when:
        def result = bookSearchRepository.searchByNativeTitle("programming")

        then:
        result.results()*.entity()*.title == ["The Rust Programming Language", "Programming Kotlin"]
        def scores = result.results()*.score()*.value()
        scores[0] > scores[1]
        scores[1] > 0
        result.totalHits() == 2
    }

    void "criteria rank book matches in a compound predicate with a #termSource term"() {
        given:
        def operations = context.getBean(NitriteRepositoryOperations)
        def cb = operations.criteriaBuilder
        def query = cb.createQuery(SearchResults)
        def book = query.from(Book)
        def fields = [book.get("title"), book.get("description")]
        def term = bound ? cb.parameter(String, null, "programming") : cb.literal("programming")
        def match = cb.textMatch(fields, term, MatchMode.ANY)
        query.where(cb.and(cb.gt(book.get("pages"), 300), cb.or(cb.equal(book.get("author"), "Goetz"), match)))
        query.orderBy(cb.desc(cb.searchScore(fields, term, MatchMode.ANY)))

        when:
        def result = operations.findOne(query)

        then:
        result.results()*.entity()*.title ==
            ["The Rust Programming Language", "Programming Kotlin", "Java Concurrency in Practice"]
        def scores = result.results()*.score()*.value()
        scores[0] > scores[1]
        scores[1] > scores[2]
        scores[2] == 0
        result.totalHits() == 3

        where:
        termSource | bound
        "bound"    | true
        "literal"  | false
    }

    void "negated criteria text matches exclude hits and leave zero scores"() {
        given:
        def operations = context.getBean(NitriteRepositoryOperations)
        def cb = operations.criteriaBuilder
        def query = cb.createQuery(SearchResults)
        def book = query.from(Book)
        def match = cb.textMatch(book.get("title"), cb.literal("programming"), MatchMode.ANY)
        query.where(cb.not(match))
        query.orderBy(cb.desc(book.get("pages")))

        when:
        def result = operations.findOne(query)

        then:
        result.results()*.entity()*.title ==
            ["Java Concurrency in Practice", "Baking Bread", "Cooking with Coffee"]
        result.results()*.score()*.value() == [0d, 0d, 0d]
        result.totalHits() == 3
    }
}
