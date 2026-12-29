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
import io.micronaut.data.model.search.TextSearchSupport;
import io.micronaut.data.model.runtime.RuntimeEntityRegistry;
import io.micronaut.data.model.search.SearchCapability;
import io.micronaut.data.annotation.search.Searchable;
import io.micronaut.data.runtime.search.SearchCapabilities;
import jakarta.inject.Singleton;

import java.util.Set;
import java.util.EnumSet;

/**
 * Reports the search capabilities Nitrite supports for searchable entities.
 *
 * @since 5.3.0
 */
@Internal
@Singleton
final class NitriteSearchCapabilities implements SearchCapabilities {

    private final RuntimeEntityRegistry entityRegistry;

    NitriteSearchCapabilities(RuntimeEntityRegistry entityRegistry) {
        this.entityRegistry = entityRegistry;
    }

    @Override
    public Set<SearchCapability> getSearchCapabilities(Class<?> entityType) {
        var entity = entityRegistry.getEntity(entityType);
        if (!entity.getAnnotationMetadata().hasAnnotation(Searchable.class) || TextSearchSupport.searchFields(entity).isEmpty()) {
            return Set.of();
        }
        return EnumSet.of(SearchCapability.FIELD_SCOPE, SearchCapability.PHRASE, SearchCapability.PREFIX);
    }
}
