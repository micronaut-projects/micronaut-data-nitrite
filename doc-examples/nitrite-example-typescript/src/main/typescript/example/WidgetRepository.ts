import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { UUID } from "java:java.util";
import { Widget } from "./Widget";

export interface WidgetRepository extends CrudRepository<Widget, UUID> {
}

@NitriteRepository
export abstract class WidgetRepository {
}
