import { NitriteRepository } from "java:io.micronaut.data.nitrite.annotation";
import { CrudRepository } from "java:io.micronaut.data.repository";
import { Student } from "./Student";

export interface StudentRepository extends CrudRepository<Student, string> {
}

@NitriteRepository
export abstract class StudentRepository {
    abstract findByName(name: string): Student | null;
}
