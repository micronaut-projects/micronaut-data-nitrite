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

import io.micronaut.core.annotation.Introspected;
import io.micronaut.data.intercept.RepositoryMethodKey;
import io.micronaut.data.model.search.SearchCapability;
import io.micronaut.data.model.search.SearchQuery;
import io.micronaut.data.model.search.UnsupportedSearchFeatureException;
import io.micronaut.data.operations.RepositoryOperations;
import io.micronaut.data.runtime.intercept.criteria.SearchQueryInterceptor;
import jakarta.inject.Singleton;
import io.micronaut.aop.MethodInvocationContext;

/**
 * Adds Nitrite's unsupported vector-search check to the shared query interceptor.
 */
@Introspected
@Singleton
final class NitriteSearchQueryInterceptor extends SearchQueryInterceptor {

    NitriteSearchQueryInterceptor(RepositoryOperations operations) {
        super(operations);
    }

    @Override
    public Object intercept(RepositoryMethodKey methodKey, MethodInvocationContext<Object, Object> context) {
        for (Object parameter : context.getParameterValues()) {
            if (parameter instanceof SearchQuery query && query.getVector() != null) {
                throw new UnsupportedSearchFeatureException(SearchCapability.VECTOR, "Nitrite");
            }
        }
        return super.intercept(methodKey, context);
    }
}
