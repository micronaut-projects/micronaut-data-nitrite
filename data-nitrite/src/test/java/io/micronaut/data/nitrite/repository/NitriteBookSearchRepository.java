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
package io.micronaut.data.nitrite.repository;

import io.micronaut.data.annotation.Query;
import io.micronaut.data.model.Pageable;
import io.micronaut.data.model.search.SearchResults;
import io.micronaut.data.nitrite.annotation.NitriteRepository;
import io.micronaut.data.search.tck.entities.Book;
import io.micronaut.data.search.tck.repositories.BookSearchRepository;

import java.util.List;

@NitriteRepository
public interface NitriteBookSearchRepository extends BookSearchRepository {
    SearchResults<Book> searchByDescriptionSearchPhrase(String phrase);

    List<Book> findByTitleSearchPrefix(String prefix);

    SearchResults<Book> searchByPagesGreaterThanAndSearch(int pages, String query, Pageable pageable);

    SearchResults<Book> searchByAuthorOrSearch(String author, String query, Pageable pageable);

    @Query("""
        {"title": {"$text": :term}}
        """)
    SearchResults<Book> searchByNativeTitle(String term);

    @Query("""
        {"author": :author, "title": {"$text": :term}}
        """)
    SearchResults<Book> searchByNativeAuthorAndTitle(String author, String term);
}
