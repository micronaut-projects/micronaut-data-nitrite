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
import io.micronaut.core.annotation.Nullable;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.util.Objects;

/**
 * Keeps a temporal version moving forward on every update.
 *
 * <p>The version comes from the clock, which can repeat a value or move backwards. A version that
 * stays the same lets a caller holding it overwrite the update it has not seen, and one that moves
 * back can later become a version that some caller still holds. Neither is caught by the equality
 * that optimistic locking checks.
 *
 * @since 5.2.0
 */
@Internal
public final class TemporalVersions {

    private TemporalVersions() {
    }

    /**
     * The version to store: the one from the clock when it is later than the previous version, or
     * else the smallest step after the previous version that its stored form can tell apart.
     *
     * <p>A {@link java.time.LocalTime} wraps at midnight in both cases, as it has no later value.
     *
     * @param previous the version that the update replaces
     * @param next     the version generated from the clock
     * @return the version to store; {@code next} itself when the version is not temporal
     */
    public static @Nullable Object next(@Nullable Object previous, @Nullable Object next) {
        if (!(previous instanceof Temporal before) || !(next instanceof Temporal after) || isLater(before, after)) {
            return next;
        }
        return before.plus(1, before instanceof LocalDate ? ChronoUnit.DAYS : ChronoUnit.NANOS);
    }

    private static boolean isLater(Temporal previous, Temporal next) {
        if (previous.isSupported(ChronoField.INSTANT_SECONDS) && next.isSupported(ChronoField.INSTANT_SECONDS)) {
            return Instant.from(next).isAfter(Instant.from(previous));
        }
        Object storedPrevious = ValueConverter.toFilterValueStatic(previous);
        Object storedNext = ValueConverter.toFilterValueStatic(next);
        return storedPrevious instanceof Number previousNumber && storedNext instanceof Number nextNumber
            ? nextNumber.longValue() > previousNumber.longValue()
            : !Objects.equals(storedPrevious, storedNext);
    }
}
