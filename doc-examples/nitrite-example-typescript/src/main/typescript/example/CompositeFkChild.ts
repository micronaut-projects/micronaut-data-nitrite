import { GeneratedValue, Id, MappedEntity, Relation } from "java:io.micronaut.data.annotation";
import { JoinColumn, JoinColumns } from "java:io.micronaut.data.annotation.sql";
import { CompositeFkParent } from "./CompositeFkParent";

// tag::composite-fk-child[]
@MappedEntity
export class CompositeFkChild {
    @Id
    @GeneratedValue
    id: string | null = null;

    constructor( // <1>
        public name: string,
        @Relation(Relation.Kind.MANY_TO_ONE)
        @JoinColumns([
            JoinColumn({ name: "fk_tenant_id", referencedColumnName: "tenantId" }),
            JoinColumn({ name: "fk_ref_id", referencedColumnName: "refId" })
        ])
        public parent: CompositeFkParent
    ) {
    }
}
// end::composite-fk-child[]
