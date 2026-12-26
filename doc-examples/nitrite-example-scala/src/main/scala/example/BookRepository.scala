package example

import io.micronaut.data.annotation.{Id, Join}
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository
import io.micronaut.data.repository.jpa.JpaSpecificationExecutor
import io.micronaut.data.repository.jpa.criteria.PredicateSpecification

import java.util.Optional

// tag::repository[]
@NitriteRepository
trait BookRepository extends CrudRepository[Book, String], JpaSpecificationExecutor[Book] {
// end::repository[]

  def findByTitle(title: String): Optional[Book]

  // tag::join-students[]
  // Eagerly fetch students for all books (MANY_TO_MANY)
  @Join("students")
  override def findAll(): java.util.List[Book]
  // end::join-students[]

  // tag::update[]
  def update(@Id id: String, title: String): Unit
  // end::update[]

  // tag::findByAuthorName[]
  def findByAuthorName(authorName: String): List[Book]
  // end::findByAuthorName[]

  // tag::case-insensitive[]
  // Case-insensitive search by title
  def findByTitleIgnoreCase(title: String): List[Book]

  // Case-insensitive contains
  def findByTitleContainsIgnoreCase(keyword: String): List[Book]
  // end::case-insensitive[]

  // tag::in-queries[]
  // IN query with List parameter
  def findByTitleIn(titles: java.util.List[String]): List[Book]

  // IN query with array parameter
  def findByTitleIn(titles: Array[String]): List[Book]

  // NOT IN query
  def findByTitleNotIn(titles: java.util.List[String]): List[Book]
  // end::in-queries[]

  // tag::projections[]
  // Single-field projection - returns List[String], which can contain duplicates
  def findDistinctTitle(): List[String]

  // Count query - returns Long
  def countByAuthorId(authorId: String): Long

  // Aggregate functions
  def countByTitle(title: String): Long
  // end::projections[]

// tag::repository[]
}
// end::repository[]

object BookRepository:

  object Specifications:

    // tag::association-navigation[]
    def authorNameEquals(name: String): PredicateSpecification[Book] =
      (root, criteriaBuilder) =>
        criteriaBuilder.equal(root.get[Author]("author").get[String]("name"), name)
    // end::association-navigation[]
