import { Page, Pageable, Sort } from "java:io.micronaut.data.model";
import { PredicateSpecification } from "java:io.micronaut.data.repository.jpa.criteria";
import { Inject, Singleton } from "java:jakarta.inject";
import type { long } from "micronaut";
import { Person } from "./Person";
import { ageIsLessThan, nameEquals, PersonRepository, setNewName } from "./PersonRepository";

@Singleton
export class PersonRepositoryExample {
    @Inject personRepository!: PersonRepository;

    query(): string {
        // tag::find[]
        const denis = this.personRepository.findOne(nameEquals("Denis")).orElse(null);

        const countAgeLess30 = this.personRepository.count(ageIsLessThan(30));

        const countAgeLess20 = this.personRepository.count(ageIsLessThan(20));

        const countAgeLess30NotDenis = this.personRepository.count(
            ageIsLessThan(30).and(PredicateSpecification.not(nameEquals("Denis"))));

        const people = this.personRepository.findAll(nameEquals("Denis").or(nameEquals("Josh")));
        // end::find[]
        return [denis?.age, countAgeLess30, countAgeLess20, countAgeLess30NotDenis, [...people].length].join();
    }

    // tag::sorting-pagination-usage[]
    sortingAndPagination(): Page<Person> {
        const pageable = Pageable.from(0, 10, Sort.of(Sort.Order.asc("name")));
        return this.personRepository.findAll(ageIsLessThan(30), pageable);
    }
    // end::sorting-pagination-usage[]

    update(): long {
        // tag::update[]
        const recordsUpdated = this.personRepository.updateAll(setNewName("Steven", nameEquals("Denis")));
        // end::update[]
        return recordsUpdated;
    }

    delete(): long {
        // tag::delete[]
        const recordsDeleted = this.personRepository.deleteAll(nameEquals("Denis"));
        // end::delete[]
        return recordsDeleted;
    }
}
