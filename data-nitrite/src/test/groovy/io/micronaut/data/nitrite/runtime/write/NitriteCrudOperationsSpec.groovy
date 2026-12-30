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
package io.micronaut.data.nitrite.runtime.write

import io.micronaut.data.nitrite.runtime.CountingOperationsHelper
import org.dizitart.no2.Nitrite
import org.dizitart.no2.collection.Document
import org.dizitart.no2.filters.Filter
import spock.lang.Specification

class NitriteCrudOperationsSpec extends Specification {

    void "an update matches and writes through one Nitrite operation"() {
        given:
        def database = Nitrite.builder().openOrCreate()
        def collection = database.getCollection("books")
        collection.insert(Document.createDocument("version", 0))
        int evaluations = 0
        Filter versionFilter = { entry -> ++evaluations == 1 && entry.second.get("version") == 0 }

        when:
        def count = NitriteCrudOperations.update(collection, versionFilter,
            Document.createDocument("version", 1), new CountingOperationsHelper())

        then:
        count == 1
        evaluations == 1
        collection.find().firstOrNull().get("version") == 1

        cleanup:
        database.close()
    }
}
