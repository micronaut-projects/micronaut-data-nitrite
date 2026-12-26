package example

import example.ExampleEvent.{EventAttempt, EventLocation, Status}
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertArrayEquals, assertEquals, assertTrue}
import org.junit.jupiter.api.{AfterEach, Test}

import java.math.BigDecimal
import java.nio.charset.StandardCharsets.UTF_8
import java.time.{Instant, LocalDate, LocalDateTime}
import java.util.Optional
// tag::json-query-operators-usage[]
// tag::type-mapping-usage[]
import scala.jdk.CollectionConverters.*

// end::type-mapping-usage[]
// end::json-query-operators-usage[]

@MicronautTest(transactional = false)
class ExampleEventRepositorySpec(repository: ExampleEventRepository):

  @AfterEach
  def cleanup(): Unit =
    repository.deleteAll()

  // tag::json-query-operators-usage[]
  @Test
  def testJsonQueryOperators(): Unit =
    val first = event("created", "hello world", Status.ACTIVE, "10.00")
    first.priority = 1
    first.tags = List("audit", "customer").asJava
    repository.save(first)

    val second = event("updated", "", Status.INACTIVE, "20.00")
    second.priority = 2
    second.tags = List("audit").asJava
    repository.save(second)

    val third = event("deleted", null, Status.ACTIVE, "30.00")
    third.tags = List("system").asJava
    repository.save(third)

    assertTrue(repository.findByTypeJson("created").isPresent)
    assertEquals(2, repository.findByTypeNotEqualJson("created").size)
    assertEquals(1, repository.findByPayloadRegex(".*world.*").size)
    assertEquals(2, repository.findByPriorityExists(true).size)
    assertEquals(2, repository.findByPriorityInJson(java.util.List.of(1, 2)).size)
    assertEquals(1, repository.findByPriorityNotInJson(java.util.List.of(1, 2)).size)
    assertEquals(1, repository.findByPayloadLike("%world%").size)
    assertEquals(2, repository.findByPriorityNot(1).size)
    assertEquals(2, repository.findByPayloadEmpty(true).size)
    assertEquals(1, repository.findByTagsAll(java.util.List.of("audit", "customer")).size)

    val eventDate = LocalDate.of(2024, 1, 1)
    assertEquals(List("created"), repository.findByEventDateCamelCase(eventDate).map(_.`type`))
    assertEquals(List("created"), repository.findByEventDateSnakeCase(eventDate).map(_.`type`))
  // end::json-query-operators-usage[]

  // tag::aggregation-usage[]
  @Test
  def testAggregations(): Unit =
    repository.save(event("created", "a", Status.ACTIVE, "10.00"))
    repository.save(event("updated", "b", Status.ACTIVE, "30.00"))
    repository.save(event("archived", "c", Status.INACTIVE, "100.00"))

    assertEquals(30.0, repository.findMaxScoreByStatus(Status.ACTIVE).orElseThrow())
    assertEquals(10.0, repository.findMinScoreByStatus(Status.ACTIVE).orElseThrow())
    assertEquals(40.0, repository.findSumScoreByStatus(Status.ACTIVE).orElseThrow())
    assertEquals(20.0, repository.findAvgScoreByStatus(Status.ACTIVE).orElseThrow())
    assertEquals(LocalDate.of(2024, 1, 2), repository.findMaxEventDateByStatus(Status.ACTIVE).orElseThrow())
    assertEquals(LocalDate.of(2024, 1, 1), repository.findMinEventDateByStatus(Status.ACTIVE).orElseThrow())
    assertEquals(3, repository.countDistinctType())
  // end::aggregation-usage[]

  // tag::json-project-usage[]
  @Test
  def testJsonProject(): Unit =
    repository.save(event("created", "a", Status.ACTIVE, "10.00"))
    repository.save(event("updated", "b", Status.ACTIVE, "20.00"))
    repository.save(event("archived", "c", Status.INACTIVE, "30.00"))

    val activeTypes = repository.findTypesByStatus(Status.ACTIVE)

    assertEquals(List("created", "updated"), activeTypes)
  // end::json-project-usage[]

  // tag::dto-projection-usage[]
  @Test
  def testDtoProjection(): Unit =
    repository.save(event("created", "a", Status.ACTIVE, "10.00"))
    repository.save(event("updated", "b", Status.ACTIVE, "20.00"))
    repository.save(event("archived", "c", Status.INACTIVE, "30.00"))

    val summaries = repository.findByStatus(Status.ACTIVE)

    assertEquals(List("created", "updated"), summaries.map(_.`type`))
  // end::dto-projection-usage[]

  // tag::type-mapping-usage[]
  @Test
  def testTypeMappingRoundTrip(): Unit =
    val occurredAt = Instant.parse("2024-01-01T10:15:30Z")
    val eventDateTime = LocalDateTime.of(2024, 1, 1, 10, 15, 30)
    val typed = event("typed", "payload", Status.PENDING, "123.45")
    typed.eventDate = LocalDate.of(2024, 1, 1)
    typed.occurredAt = occurredAt
    typed.eventDateTime = eventDateTime
    typed.data = "payload-bytes".getBytes(UTF_8)
    typed.metadata = Map("source" -> "docs", "tenant" -> "primary").asJava
    typed.attempts = Map(
      "first" -> EventAttempt("worker-a", 1),
      "second" -> EventAttempt("worker-b", 2)
    ).asJava
    typed.note = Optional.of("optional note")
    typed.location = EventLocation("eu-west", "zone-a")

    val saved = repository.save(typed)
    val reloaded = repository.findById(saved.id).orElseThrow()

    assertEquals(Status.PENDING, reloaded.status) // <1>
    assertEquals(LocalDate.of(2024, 1, 1), reloaded.eventDate) // <2>
    assertEquals(eventDateTime, reloaded.eventDateTime) // <2>
    assertEquals(occurredAt, reloaded.occurredAt) // <2>
    assertEquals(BigDecimal("123.45"), reloaded.amount) // <3>
    assertArrayEquals("payload-bytes".getBytes(UTF_8), reloaded.data) // <4>
    assertEquals("docs", reloaded.metadata.get("source")) // <5>
    assertEquals("worker-a", reloaded.attempts.get("first").handler) // <5>
    assertEquals(2, reloaded.attempts.get("second").retries) // <5>
    assertEquals(Optional.of("optional note"), reloaded.note) // <6>
    assertEquals("eu-west", reloaded.location.region) // <7>
  // end::type-mapping-usage[]

  private def event(eventType: String, payload: String, status: Status, amount: String): ExampleEvent =
    val event = ExampleEvent(eventType, payload, status, BigDecimal(amount))
    event.score = amount.toDouble
    event.eventDate = eventType match
      case "created" => LocalDate.of(2024, 1, 1)
      case "updated" => LocalDate.of(2024, 1, 2)
      case _ => LocalDate.of(2024, 1, 3)
    event
