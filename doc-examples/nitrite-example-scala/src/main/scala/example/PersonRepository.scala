package example

import io.micronaut.data.model.{Page, Pageable, Sort}
import io.micronaut.data.model.jpa.criteria.PersistentEntityCriteriaBuilder
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository
import io.micronaut.data.repository.jpa.JpaSpecificationExecutor
import io.micronaut.data.repository.jpa.criteria.{
  DeleteSpecification,
  PredicateSpecification,
  QuerySpecification,
  UpdateSpecification
}

// tag::find[]
// tag::sorting-pagination[]
import java.util.{List as JList, Optional}

// end::sorting-pagination[]
// end::find[]

// tag::repository[]
@NitriteRepository
trait PersonRepository extends CrudRepository[Person, String], JpaSpecificationExecutor[Person] {
// end::repository[]

  // tag::find[]
  override def findOne(spec: PredicateSpecification[Person]): Optional[Person]

  override def findOne(spec: QuerySpecification[Person]): Optional[Person]

  override def findAll(spec: PredicateSpecification[Person]): JList[Person]

  override def findAll(spec: QuerySpecification[Person]): JList[Person]

  override def findAll(spec: PredicateSpecification[Person], sort: Sort): JList[Person]

  override def findAll(spec: QuerySpecification[Person], sort: Sort): JList[Person]

  override def findAll(spec: PredicateSpecification[Person], pageable: Pageable): Page[Person]

  override def findAll(spec: QuerySpecification[Person], pageable: Pageable): Page[Person]
  // end::find[]

  // tag::count[]
  override def count(spec: PredicateSpecification[Person]): Long

  override def count(spec: QuerySpecification[Person]): Long
  // end::count[]

  // tag::update[]
  override def updateAll(spec: UpdateSpecification[Person]): Long
  // end::update[]

  // tag::delete[]
  override def deleteAll(spec: PredicateSpecification[Person]): Long

  override def deleteAll(spec: DeleteSpecification[Person]): Long
  // end::delete[]

  // tag::sorting-pagination[]
  // Sorting with Sort
  def findAll(sort: Sort): JList[Person]

  // Pagination with Pageable
  def findAll(pageable: Pageable): Page[Person]
  // end::sorting-pagination[]

// tag::repository[]
}
// end::repository[]

// tag::allSpecifications[]
object PersonRepository:

  object Specifications:

    def nameEquals(name: String): PredicateSpecification[Person] =
      (root, criteriaBuilder) => criteriaBuilder.equal(root.get[String]("name"), name)

    def ageIsLessThan(age: Int): PredicateSpecification[Person] =
      (root, criteriaBuilder) => criteriaBuilder.lessThan(root.get[Integer]("age"), age)

    def setNewName(newName: String): UpdateSpecification[Person] =
      (root, query, criteriaBuilder) =>
        // tag::setUpdate[]
        query.set(root.get[String]("name"), newName)
        // end::setUpdate[]
        null

    def interestsContains(interest: String): PredicateSpecification[Person] =
      (root, criteriaBuilder) =>
        criteriaBuilder.asInstanceOf[PersistentEntityCriteriaBuilder]
          .arrayContains(root.get[String]("interests"), criteriaBuilder.literal(interest))
// end::allSpecifications[]
