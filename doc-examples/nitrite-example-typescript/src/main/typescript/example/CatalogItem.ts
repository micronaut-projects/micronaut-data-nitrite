import { GeneratedValue, Id, Index, MappedEntity } from "java:io.micronaut.data.annotation";

// tag::unique-index[]
@MappedEntity
export class CatalogItem {
    @Id
    @GeneratedValue
    id: string | null = null;

    @Index({ columns: "sku", unique: true })
    sku: string;

    name: string;

    constructor(sku: string, name: string) {
        this.sku = sku;
        this.name = name;
    }
}
// end::unique-index[]
