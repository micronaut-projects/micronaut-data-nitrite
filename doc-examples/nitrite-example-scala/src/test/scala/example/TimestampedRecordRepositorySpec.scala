package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{AfterEach, Test}

// tag::pre-persist-listener-usage[]
import scala.jdk.CollectionConverters.*

// end::pre-persist-listener-usage[]

@MicronautTest(transactional = false)
class TimestampedRecordRepositorySpec(repository: TimestampedRecordRepository):

  @AfterEach
  def cleanup(): Unit =
    repository.deleteAll()

  // tag::pre-persist-listener-usage[]
  @Test
  def testPrePersistListenerCanVeto(): Unit =
    repository.saveAll(List(
      TimestampedRecord("keep"),
      TimestampedRecord("veto-me")
    ).asJava)

    val records = repository.findAll().asScala
    assertEquals(List("keep"), records.map(_.name).toList)
  // end::pre-persist-listener-usage[]
