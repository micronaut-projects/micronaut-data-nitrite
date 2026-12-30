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

import io.micronaut.aop.InterceptedMethod;
import io.micronaut.aop.InterceptorBean;
import io.micronaut.aop.MethodInterceptor;
import io.micronaut.aop.MethodInvocationContext;
import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.core.annotation.Order;
import io.micronaut.data.annotation.search.HybridSearchMethod;
import io.micronaut.data.model.search.SearchCapability;
import io.micronaut.data.model.search.SearchQuery;
import io.micronaut.data.model.search.UnsupportedSearchFeatureException;
import io.micronaut.data.nitrite.annotation.NitriteRepository;
import io.micronaut.data.runtime.convert.DataConversionService;

import java.util.Arrays;

/**
 * Rejects vector requests before the shared search interceptor validates the vector property.
 *
 * @since 5.3.0
 */
@InterceptorBean(NitriteRepository.class)
@Internal
@Order(-100)
final class NitriteSearchQueryInterceptor implements MethodInterceptor<Object, Object> {
    private final DataConversionService conversionService;

    NitriteSearchQueryInterceptor(DataConversionService conversionService) {
        this.conversionService = conversionService;
    }

    @Override
    public @Nullable Object intercept(MethodInvocationContext<Object, Object> context) {
        if (context.hasAnnotation(HybridSearchMethod.class)
            || Arrays.stream(context.getParameterValues()).anyMatch(value -> value instanceof SearchQuery query && query.getVector() != null)) {
            return InterceptedMethod.of(context, conversionService)
                .handleException(new UnsupportedSearchFeatureException(SearchCapability.VECTOR, "Nitrite"));
        }
        return context.proceed();
    }
}
