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

import io.micronaut.data.nitrite.repository.FullTextBookRepository
import io.micronaut.data.nitrite.model.FullTextBook
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import jakarta.inject.Inject
import org.dizitart.no2.Nitrite
import spock.lang.Specification

@MicronautTest(transactional = false)
class NitriteFullTextSearchSpec extends Specification {

    @Inject
    FullTextBookRepository bookRepository

    @Inject
    Nitrite nitrite

    def cleanup() {
        bookRepository.deleteAll()
    }

    void "a full-text index is created for an annotated property"() {
        when:
        bookRepository.count()

        then:
        nitrite.getCollection("FullTextBook").hasIndex("description")
    }

    void "a text query returns matching documents and excludes non-matches"() {
        given:
        bookRepository.saveAll([
                new FullTextBook("NYC Guide", "A guide to New York City attractions and restaurants"),
                new FullTextBook("Boston Travel", "Explore historic sites and museums"),
                new FullTextBook("Food Guide", "Restaurants in major American cities"),
        ])

        when:
        def results = bookRepository.searchByDescription("New York")

        then:
        results*.title == ["NYC Guide"]
    }
}
