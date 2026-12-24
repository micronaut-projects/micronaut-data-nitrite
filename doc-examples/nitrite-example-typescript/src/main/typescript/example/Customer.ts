import { GeneratedValue, Id, MappedEntity } from "java:io.micronaut.data.annotation";
import { Address } from "./Address";

// tag::customer[]
@MappedEntity
export class Customer {
    @Id
    @GeneratedValue
    id: string | null = null;

    constructor(public name: string, public address: Address) {
    }
}
// end::customer[]
