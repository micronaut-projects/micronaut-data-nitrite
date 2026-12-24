import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { Address } from "./Address";
import { Customer } from "./Customer";
import { CustomerRepository } from "./CustomerRepository";

@MicronautTest({ transactional: false })
export class AssociationMappingSpec {
    @Inject customerRepository!: CustomerRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.customerRepository.deleteAll();
    }

    // tag::embedded-address-usage[]
    @Test
    async testEmbeddedAddress(): Promise<void> {
        const address = new Address("123 Main St", "New York", "10001");
        const customer = await this.customerRepository.save(new Customer("Jane Doe", address));

        const saved = (await this.customerRepository.findById(customer.id!)).orElseThrow();
        Assertions.assertEquals("123 Main St", saved.address.street);
        Assertions.assertEquals("New York", saved.address.city);
        Assertions.assertEquals("10001", saved.address.zipCode);
    }
    // end::embedded-address-usage[]
}
