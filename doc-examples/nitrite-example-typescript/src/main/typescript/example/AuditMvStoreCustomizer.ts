import { NitriteConfiguration } from "java:io.micronaut.data.nitrite.conf";
import { MvStoreModuleCustomizer } from "java:io.micronaut.data.nitrite.mvstore";
import { Singleton } from "java:jakarta.inject";
import { MVStoreModuleBuilder } from "java:org.dizitart.no2.mvstore";

// tag::mvstore-customizer[]
@Singleton
export class AuditMvStoreCustomizer implements MvStoreModuleCustomizer.Required {
    customize(configuration: NitriteConfiguration, builder: MVStoreModuleBuilder): void {
        if (configuration.getName() === "audit") {
            builder.autoCommitBufferSize(4096);
        }
    }
}
// end::mvstore-customizer[]
