package example

import example.PersonRepository.Specifications.*
import io.micronaut.data.model.{Pageable, Sort}
import io.micronaut.data.repository.jpa.criteria.PredicateSpecification.not
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{AfterEach, Test}

import scala.jdk.CollectionConverters.*

@MicronautTest(transactional = false)
class PersonRepositoryTest(personRepository: PersonRepository):

  @AfterEach
  def cleanup(): Unit =
    personRepository.deleteAll()

  @Test
  def testSaveAndFind(): Unit =
    val saved = personRepository.save(Person("Denis", 30, List("Java", "Micronaut")))

    val found = personRepository.findOne(nameEquals("Denis")).orElseThrow()
    assertEquals(saved, found)
    assertEquals(List("Java", "Micronaut"), found.interests)

  @Test
  def testArrayContains(): Unit =
    save(Person("Denis", 30, List("Java", "Micronaut")), Person("Josh", 25, List("Go")))

    assertEquals(List("Denis"), personRepository.findAll(interestsContains("Micronaut")).asScala.map(_.name).toList)

  @Test
  def testCountSpecifications(): Unit =
    save(Person("Denis", 30), Person("Josh", 25), Person("John", 35))

    assertEquals(3, personRepository.count(ageIsLessThan(40)))
    assertEquals(0, personRepository.count(ageIsLessThan(20)))
    assertEquals(2, personRepository.count(ageIsLessThan(40).and(not(nameEquals("Denis")))))

  @Test
  def testFindAllWithSpecifications(): Unit =
    save(Person("Denis", 30), Person("Josh", 25), Person("John", 35))

    val people = personRepository.findAll(nameEquals("Denis").or(nameEquals("Josh")))
    assertEquals(Set("Denis", "Josh"), people.asScala.map(_.name).toSet)

  @Test
  def testSorting(): Unit =
    save(Person("Charlie", 30), Person("Alice", 25), Person("Bob", 35))

    val sorted = personRepository.findAll(Sort.of(Sort.Order.asc("name")))
    assertEquals(List("Alice", "Bob", "Charlie"), sorted.asScala.map(_.name).toList)

  @Test
  def testPagination(): Unit =
    save((1 to 10).map(i => Person(s"Person$i", 20 + i))*)

    val page = personRepository.findAll(Pageable.from(0, 5, Sort.of(Sort.Order.asc("name"))))
    assertEquals(10, page.getTotalSize)
    assertEquals(2, page.getTotalPages)
    assertEquals(5, page.getContent.size)

  @Test
  def testSortingAndPaginationCombined(): Unit =
    save(Person("Denis", 30), Person("Josh", 25), Person("John", 35), Person("Alice", 20))

    val page = personRepository.findAll(Pageable.from(0, 2, Sort.of(Sort.Order.asc("name"))))
    assertEquals(4, page.getTotalSize)
    assertEquals(List("Alice", "Denis"), page.getContent.asScala.map(_.name).toList)

  @Test
  def testUpdateAll(): Unit =
    save(Person("Denis", 30), Person("Denis Jr", 25))

    assertEquals(1, personRepository.updateAll(setNewName("Steven").where(nameEquals("Denis"))))
    assertEquals(1, personRepository.count(nameEquals("Steven")))

  @Test
  def testDeleteAll(): Unit =
    save(Person("Denis", 30), Person("Josh", 25), Person("John", 35))

    assertEquals(1, personRepository.deleteAll(nameEquals("Denis")))
    assertEquals(2, personRepository.count())

  private def save(people: Person*): Unit =
    personRepository.saveAll(people.asJava)
