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

import io.micronaut.data.model.search.SearchCapability
import io.micronaut.data.model.search.SearchQuery
import io.micronaut.data.model.Pageable
import io.micronaut.data.model.Sort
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
}
