package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertTrue}
import org.junit.jupiter.api.{AfterEach, Test}

import scala.jdk.CollectionConverters.*

@MicronautTest(transactional = false)
class CompositeIdTest(projectRepository: ProjectRepository):

  private val alpha = Project(ProjectId(1, 100), "Project Alpha")
  private val beta = Project(ProjectId(2, 200), "Project Beta")

  @AfterEach
  def cleanup(): Unit =
    projectRepository.deleteAll()

  @Test
  def testCompositeIdSave(): Unit =
    assertEquals(alpha, projectRepository.save(alpha))
    assertEquals(1, projectRepository.count())

  @Test
  def testCompositeIdFind(): Unit =
    projectRepository.saveAll(List(alpha, beta).asJava)

    assertEquals(alpha, projectRepository.findById(ProjectId(1, 100)).orElseThrow())

  @Test
  def testFindByName(): Unit =
    projectRepository.saveAll(List(alpha, beta).asJava)

    assertEquals(beta, projectRepository.findByName("Project Beta").orElseThrow())

  @Test
  def testCompositeIdDelete(): Unit =
    projectRepository.save(alpha)
    projectRepository.deleteById(alpha.projectId)

    assertTrue(projectRepository.findById(alpha.projectId).isEmpty)
