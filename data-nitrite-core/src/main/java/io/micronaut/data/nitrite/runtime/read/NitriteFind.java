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
package io.micronaut.data.nitrite.runtime.read;

import io.micronaut.core.annotation.Internal;
import io.micronaut.core.annotation.Nullable;
import org.dizitart.no2.collection.FindOptions;
import org.dizitart.no2.common.SortOrder;
import org.dizitart.no2.common.SortableFields;
import org.dizitart.no2.filters.AndFilter;
import org.dizitart.no2.filters.Filter;
import org.dizitart.no2.filters.TextFilter;

import static org.dizitart.no2.common.Constants.DOC_ID;

/**
 * A find, and what is left for the adapter to do once it returns.
 *
 * @param options the find options
 * @param sortPlan the plan to order the returned documents with, or {@code null} when the find
 *                 carries the whole sort itself
 * @since 5.2.0
 */
@Internal
public record NitriteFind(FindOptions options, @Nullable NitriteSortPlan sortPlan) {

    /**
     * Adds a document key tie-breaker when Nitrite could mistake text-index order for field order.
     *
     * @param filter the find filter
     * @param options the sort options to update
     */
    public static void preserveTextSort(Filter filter, FindOptions options) {
        SortableFields sort = options.orderBy();
        Filter candidate = filter instanceof AndFilter and ? and.getFilters().getFirst() : filter;
        if (candidate instanceof TextFilter text && sort != null && sort.getSortingOrders().size() == 1
            && text.getField().equals(sort.getSortingOrders().getFirst().getFirst())) {
            sort.addField(DOC_ID, SortOrder.Ascending);
        }
    }
}
