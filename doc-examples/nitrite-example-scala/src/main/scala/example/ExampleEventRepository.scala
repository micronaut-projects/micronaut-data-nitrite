package example

import io.micronaut.data.annotation.Query
import io.micronaut.data.nitrite.annotation.NitriteRepository
import io.micronaut.data.repository.CrudRepository

import java.time.LocalDate
import java.util.Optional

// tag::json-query-operators[]
// tag::json-project[]
// tag::dto-projection-repository[]
// tag::aggregations[]
@NitriteRepository
trait ExampleEventRepository extends CrudRepository[ExampleEvent, String] {
// end::json-query-operators[]
// end::json-project[]
// end::dto-projection-repository[]
// end::aggregations[]

  // tag::json-query-operators[]
  @Query("""{"type": {"$eq": :type}}""")
  def findByTypeJson(`type`: String): Optional[ExampleEvent]

  @Query("""{"type": {"$ne": :type}}""")
  def findByTypeNotEqualJson(`type`: String): List[ExampleEvent]

  @Query("""{"payload": {"$regex": :pattern}}""")
  def findByPayloadRegex(pattern: String): List[ExampleEvent]

  @Query("""{"priority": {"$exists": :exists}}""")
  def findByPriorityExists(exists: Boolean): List[ExampleEvent]

  @Query("""{"priority": {"$in": :priorities}}""")
  def findByPriorityInJson(priorities: java.util.List[Integer]): List[ExampleEvent]

  @Query("""{"priority": {"$nin": :priorities}}""")
  def findByPriorityNotInJson(priorities: java.util.List[Integer]): List[ExampleEvent]

  @Query("""{"payload": {"$like": :pattern}}""")
  def findByPayloadLike(pattern: String): List[ExampleEvent]

  @Query("""{"priority": {"$not": {"$eq": :priority}}}""")
  def findByPriorityNot(priority: Int): List[ExampleEvent]

  @Query("""{"payload": {"$empty": :empty}}""")
  def findByPayloadEmpty(empty: Boolean): List[ExampleEvent]

  @Query("""{"tags": {"$all": :tags}}""")
  def findByTagsAll(tags: java.util.List[String]): List[ExampleEvent]
  // end::json-query-operators[]

  // tag::json-field-names[]
  @Query("""{"eventDate": {"$eq": :eventDate}}""")
  def findByEventDateCamelCase(eventDate: LocalDate): List[ExampleEvent]

  @Query("""{"event_date": {"$eq": :eventDate}}""")
  def findByEventDateSnakeCase(eventDate: LocalDate): List[ExampleEvent]
  // end::json-field-names[]

  // tag::json-project[]
  @Query("""{"$project": "type", "status": {"$eq": :status}}""")
  def findTypesByStatus(status: ExampleEvent.Status): List[String]
  // end::json-project[]

  // tag::dto-projection-repository[]
  def findByStatus(status: ExampleEvent.Status): List[EventSummary]
  // end::dto-projection-repository[]

  // tag::aggregations[]
  def findMaxScoreByStatus(status: ExampleEvent.Status): Optional[Double]

  def findMinScoreByStatus(status: ExampleEvent.Status): Optional[Double]

  def findSumScoreByStatus(status: ExampleEvent.Status): Optional[Double]

  def findAvgScoreByStatus(status: ExampleEvent.Status): Optional[Double]

  def findMaxEventDateByStatus(status: ExampleEvent.Status): Optional[LocalDate]

  def findMinEventDateByStatus(status: ExampleEvent.Status): Optional[LocalDate]

  def countDistinctType(): Long
  // end::aggregations[]

// tag::json-query-operators[]
// tag::json-project[]
// tag::dto-projection-repository[]
// tag::aggregations[]
}
// end::json-query-operators[]
// end::json-project[]
// end::dto-projection-repository[]
// end::aggregations[]
