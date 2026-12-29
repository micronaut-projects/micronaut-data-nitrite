import { Embeddable } from "java:io.micronaut.data.annotation";

// tag::address[]
@Embeddable
export class Address {
    constructor(public street: string, public city: string, public zipCode: string) {
    }
}
// end::address[]
