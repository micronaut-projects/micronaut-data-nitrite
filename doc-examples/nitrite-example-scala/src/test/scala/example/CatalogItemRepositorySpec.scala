package example

import io.micronaut.data.exceptions.DataAccessException
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.dizitart.no2.exceptions.UniqueConstraintException
import org.junit.jupiter.api.Assertions.{assertInstanceOf, assertThrows}
import org.junit.jupiter.api.{AfterEach, Test}

@MicronautTest(transactional = false)
class CatalogItemRepositorySpec(repository: CatalogItemRepository):

  @AfterEach
  def cleanup(): Unit =
    repository.deleteAll()

  // tag::unique-index-usage[]
  @Test
  def testUniqueIndexRejectsDuplicate(): Unit =
    repository.save(CatalogItem("SKU-100", "Widget"))

    val duplicate = CatalogItem("SKU-100", "Different Widget")
    val e = assertThrows(classOf[DataAccessException], () => repository.save(duplicate))
    assertInstanceOf(classOf[UniqueConstraintException], e.getCause)
  // end::unique-index-usage[]
