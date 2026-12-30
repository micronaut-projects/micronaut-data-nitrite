package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{AfterEach, Test}

import java.time.LocalDate
import scala.jdk.CollectionConverters.*

@MicronautTest(transactional = false)
class NamingStrategyTest(repository: PersonWithDateOfBirthRepository):

  private def alice = PersonWithDateOfBirth("Alice", LocalDate.of(1990, 5, 15))
  private def bob = PersonWithDateOfBirth("Bob", LocalDate.of(1985, 10, 20))

  @AfterEach
  def cleanup(): Unit =
    repository.deleteAll()

  @Test
  def testSnakeCaseNaming(): Unit =
    val saved = repository.saveAll(List(alice, bob).asJava).asScala

    for person <- saved do
      assertEquals(person, repository.findById(person.id).orElseThrow())
    assertEquals(Set("Alice", "Bob"), saved.map(_.name).toSet)

  @Test
  def testCountAggregation(): Unit =
    repository.saveAll(List(alice, bob).asJava)

    assertEquals(1, repository.countByName("Alice"))
