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
import io.micronaut.data.nitrite.repository.NitriteBookSearchRepository
import io.micronaut.data.search.tck.AbstractTextSearchSpec
import io.micronaut.data.search.tck.repositories.BookSearchRepository

class NitriteTextSearchTckSpec extends AbstractTextSearchSpec {

    @Override
    BookSearchRepository getBookSearchRepository() {
        context.getBean(NitriteBookSearchRepository)
    }

    @Override
    Set<SearchCapability> capabilities() {
        EnumSet.of(SearchCapability.FIELD_SCOPE)
    }

    @Override
    boolean breaksScoreTiesByIdentity() {
        false
    }

    @Override
    boolean supportsStemming() {
        false
    }
}
