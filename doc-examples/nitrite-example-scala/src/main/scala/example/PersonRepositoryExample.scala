package example

import example.PersonRepository.Specifications.{ageIsLessThan, nameEquals, setNewName}
import io.micronaut.data.model.{Pageable, Sort}
import io.micronaut.data.repository.jpa.criteria.PredicateSpecification.{not, where}
import jakarta.inject.Singleton

// tag::find[]
import scala.jdk.OptionConverters.*

// end::find[]

/** The usage examples of the guide, run by `UsageExamplesTest`. */
@Singleton
class PersonRepositoryExample(personRepository: PersonRepository):

  def query(): Unit =
    // tag::find[]
    val denis = personRepository.findOne(nameEquals("Denis")).toScala

    val countAgeLess30 = personRepository.count(ageIsLessThan(30))

    val countAgeLess20 = personRepository.count(ageIsLessThan(20))

    val countAgeLess30NotDenis = personRepository.count(ageIsLessThan(30).and(not(nameEquals("Denis"))))

    val people = personRepository.findAll(where(nameEquals("Denis").or(nameEquals("Josh"))))
    // end::find[]

  // tag::sorting-pagination-usage[]
  def sortingAndPagination(): Unit =
    val pageable = Pageable.from(0, 10, Sort.of(Sort.Order.asc("name")))
    val page = personRepository.findAll(ageIsLessThan(30), pageable)
  // end::sorting-pagination-usage[]

  def update(): Unit =
    // tag::update[]
    val recordsUpdated = personRepository.updateAll(setNewName("Steven").where(nameEquals("Denis")))
    // end::update[]

  def delete(): Unit =
    // tag::delete[]
    val recordsDeleted = personRepository.deleteAll(where(nameEquals("Denis")))
    // end::delete[]
