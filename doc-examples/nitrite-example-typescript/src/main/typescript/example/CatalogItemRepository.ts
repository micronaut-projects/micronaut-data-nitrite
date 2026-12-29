import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { CatalogItem } from "./CatalogItem";

export interface CatalogItemRepository extends CrudRepository<CatalogItem, string> {
}

@NitriteRepository
export abstract class CatalogItemRepository {
}
