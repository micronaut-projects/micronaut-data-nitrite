import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { Customer } from "./Customer";

export interface CustomerRepository extends CrudRepository<Customer, string> {
}

@NitriteRepository
export abstract class CustomerRepository {
}
