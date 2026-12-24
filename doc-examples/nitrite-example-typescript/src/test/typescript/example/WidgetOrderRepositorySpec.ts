import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { Widget } from "./Widget";
import { WidgetOrder } from "./WidgetOrder";
import { WidgetOrderRepository } from "./WidgetOrderRepository";
import { WidgetRepository } from "./WidgetRepository";

@MicronautTest({ transactional: false })
export class WidgetOrderRepositorySpec {
    @Inject widgetRepository!: WidgetRepository;
    @Inject orderRepository!: WidgetOrderRepository;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.orderRepository.deleteAll();
        await this.widgetRepository.deleteAll();
    }

    // tag::uuid-association-usage[]
    @Test
    async testUuidAssociationLookup(): Promise<void> {
        const anvil = await this.widgetRepository.save(new Widget("Anvil Pro"));
        const lathe = await this.widgetRepository.save(new Widget("Lathe"));
        await this.orderRepository.save(new WidgetOrder("A-1", anvil));
        await this.orderRepository.save(new WidgetOrder("A-2", anvil));
        await this.orderRepository.save(new WidgetOrder("L-1", lathe));

        const byUuid = this.orderRepository.findByWidgetValue(anvil.id!.toString()).map(order => order.orderNumber);
        const byName = this.orderRepository.findByWidgetValue("Anvil Pro").map(order => order.orderNumber);

        Assertions.assertEquals("A-1,A-2", byUuid.sort().join());
        Assertions.assertEquals("A-1,A-2", byName.sort().join());
    }
    // end::uuid-association-usage[]
}
