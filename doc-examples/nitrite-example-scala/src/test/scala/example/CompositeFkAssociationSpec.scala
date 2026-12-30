package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{AfterEach, Test}

@MicronautTest(transactional = false)
class CompositeFkAssociationSpec(
  parentRepository: CompositeFkParentRepository,
  childRepository: CompositeFkChildRepository
):

  @AfterEach
  def cleanup(): Unit =
    childRepository.deleteAll()
    parentRepository.deleteAll()

  // tag::composite-fk-usage[]
  @Test
  def testCompositeForeignKeyJoin(): Unit =
    val parent = parentRepository.save(CompositeFkParent("tenant-a", 42L))
    childRepository.save(CompositeFkChild("child-a", parent))

    val child = childRepository.findByName("child-a").orElseThrow()

    assertEquals("tenant-a", child.parent.tenantId)
    assertEquals(42L, child.parent.refId)
  // end::composite-fk-usage[]
