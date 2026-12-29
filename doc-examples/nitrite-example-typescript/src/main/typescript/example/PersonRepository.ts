import { PersistentEntityCriteriaBuilder } from "java:io.micronaut.data.model.jpa.criteria";
import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { PageableRepository } from "java:io.micronaut.data.repository";
import { JpaSpecificationExecutor } from "java:io.micronaut.data.repository.jpa";
import { PredicateSpecification } from "java:io.micronaut.data.repository.jpa.criteria";
import { CriteriaBuilder, CriteriaUpdate, Predicate, Root } from "java:jakarta.persistence.criteria";
import type { int } from "micronaut";
import { Person } from "./Person";

// tag::repository[]
type PersonQueries = PageableRepository<Person, string> & JpaSpecificationExecutor<Person>;

export interface PersonRepository extends PersonQueries {
}

@NitriteRepository
export abstract class PersonRepository {
}
// end::repository[]

// tag::allSpecifications[]
export function nameEquals(name: string): PredicateSpecification<Person> {
    return PredicateSpecification.where<Person>((root, criteriaBuilder) => criteriaBuilder.equal(root.get("name"), name));
}

export function ageIsLessThan(age: int): PredicateSpecification<Person> {
    return PredicateSpecification.where<Person>((root, criteriaBuilder) => criteriaBuilder.lessThan(root.get("age"), age));
}

export function setNewName(newName: string, where: PredicateSpecification<Person>) {
    return (root: Root<Person>, query: CriteriaUpdate<Person>, criteriaBuilder: CriteriaBuilder): Predicate | null => {
        // tag::setUpdate[]
        query.set(root.get("name"), newName);
        // end::setUpdate[]
        return where.toPredicate(root, criteriaBuilder);
    };
}

export function interestsContains(interest: string): PredicateSpecification<Person> {
    return PredicateSpecification.where<Person>((root, criteriaBuilder) =>
        (criteriaBuilder as PersistentEntityCriteriaBuilder).arrayContains(root.get("interests"), criteriaBuilder.literal(interest)));
}
// end::allSpecifications[]
