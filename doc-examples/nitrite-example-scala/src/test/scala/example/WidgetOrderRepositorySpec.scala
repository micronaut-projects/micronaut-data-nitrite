package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.{AfterEach, Test}

@MicronautTest(transactional = false)
class WidgetOrderRepositorySpec(widgetRepository: WidgetRepository, orderRepository: WidgetOrderRepository):

  @AfterEach
  def cleanup(): Unit =
    orderRepository.deleteAll()
    widgetRepository.deleteAll()

  // tag::uuid-association-usage[]
  @Test
  def testUuidAssociationLookup(): Unit =
    val anvil = widgetRepository.save(Widget("Anvil Pro"))
    val lathe = widgetRepository.save(Widget("Lathe"))
    orderRepository.save(WidgetOrder("A-1", anvil))
    orderRepository.save(WidgetOrder("A-2", anvil))
    orderRepository.save(WidgetOrder("L-1", lathe))

    val byUuid = orderRepository.findByWidgetValue(anvil.id.toString).map(_.orderNumber).toSet
    val byName = orderRepository.findByWidgetValue("Anvil Pro").map(_.orderNumber).toSet

    assertEquals(Set("A-1", "A-2"), byUuid)
    assertEquals(Set("A-1", "A-2"), byName)
  // end::uuid-association-usage[]
