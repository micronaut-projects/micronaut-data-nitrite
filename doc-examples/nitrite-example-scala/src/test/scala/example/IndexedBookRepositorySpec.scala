package example

import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.dizitart.no2.Nitrite
import org.junit.jupiter.api.Assertions.{assertEquals, assertNotNull, assertTrue}
import org.junit.jupiter.api.{AfterEach, Test}
import org.locationtech.jts.geom.{Coordinate, Geometry, GeometryFactory}

// tag::derived-spatial-usage[]
import scala.jdk.CollectionConverters.*

// end::derived-spatial-usage[]

@MicronautTest(transactional = false)
class IndexedBookRepositorySpec(indexedBookRepository: IndexedBookRepository, nitrite: Nitrite):

  private val factory = GeometryFactory()
  private val nyc = factory.createPoint(Coordinate(-74.0060, 40.7128))
  private val boston = factory.createPoint(Coordinate(-71.0589, 42.3601))
  private val nycBox = factory.createPolygon(Array(
    Coordinate(-74.5, 40.5), // Southwest
    Coordinate(-73.5, 40.5), // Southeast
    Coordinate(-73.5, 41.0), // Northeast
    Coordinate(-74.5, 41.0), // Northwest
    Coordinate(-74.5, 40.5) // Close ring
  ))

  @AfterEach
  def cleanup(): Unit =
    indexedBookRepository.deleteAll()

  @Test
  def testSpatialIndexCreation(): Unit =
    val book = located("NYC Guide", nyc)
    indexedBookRepository.save(book)

    assertNotNull(book.id)
    assertEquals(nyc, indexedBookRepository.findById(book.id).orElseThrow().location)

  @Test
  def testNearQuery(): Unit =
    saveNycAndBoston()

    // The distance is in metres: Boston is about 300 km from NYC
    assertEquals(List("NYC Guide"), titles(indexedBookRepository.findByLocationNear(nyc, 100000)))
    assertEquals(List("NYC Guide"), titles(indexedBookRepository.findByLocationNearQuery(nyc, 100000)))
    assertEquals(2, indexedBookRepository.findByLocationNear(nyc, 400000).size)

  @Test
  def testWithinQuery(): Unit =
    saveNycAndBoston()

    assertEquals(List("NYC Guide"), titles(indexedBookRepository.findByLocationWithin(nycBox)))

  @Test
  def testIntersectsQuery(): Unit =
    saveNycAndBoston()

    val line = factory.createLineString(Array(Coordinate(-75.0, 40.0), nyc.getCoordinate))
    assertTrue(titles(indexedBookRepository.findByLocationIntersects(line)).contains("NYC Guide"))

  // tag::derived-spatial-usage[]
  @Test
  def testDerivedSpatialQueries(): Unit =
    val factory = GeometryFactory()
    val nyc = factory.createPoint(Coordinate(-74.0060, 40.7128))
    val boston = factory.createPoint(Coordinate(-71.0589, 42.3601))

    val nycBook = IndexedBook("NYC Guide", 100)
    nycBook.location = nyc
    val bostonBook = IndexedBook("Boston Guide", 80)
    bostonBook.location = boston
    indexedBookRepository.saveAll(List(nycBook, bostonBook).asJava)

    val nycBox = factory.createPolygon(Array(
      Coordinate(-74.5, 40.5),
      Coordinate(-73.5, 40.5),
      Coordinate(-73.5, 41.0),
      Coordinate(-74.5, 41.0),
      Coordinate(-74.5, 40.5)
    ))
    val crossingNyc = factory.createLineString(Array(
      Coordinate(-75.0, 40.0),
      nyc.getCoordinate
    ))

    assertTrue(indexedBookRepository.findByLocationNear(nyc, 0.5).exists(_.title == "NYC Guide"))
    assertEquals(1, indexedBookRepository.findByLocationGeoWithin(nycBox).size)
    assertTrue(indexedBookRepository.findByLocationGeoIntersects(crossingNyc).exists(_.title == "NYC Guide"))
  // end::derived-spatial-usage[]

  @Test
  def testFullTextSearch(): Unit =
    val nycGuide = IndexedBook("NYC Guide", 100)
    nycGuide.description = "A comprehensive guide to New York City attractions and restaurants"
    val bostonTravel = IndexedBook("Boston Travel", 80)
    bostonTravel.description = "Explore Boston's historic sites and museums"
    indexedBookRepository.saveAll(List(nycGuide, bostonTravel).asJava)

    assertEquals(List("NYC Guide"), titles(indexedBookRepository.searchByDescription("New York")))

  @Test
  def testCompoundIndexUsage(): Unit =
    indexedBookRepository.saveAll(List(IndexedBook("Guide", 100), IndexedBook("Guide", 500)).asJava)

    assertEquals(2, indexedBookRepository.findAll().size)
    val indexedFields = nitrite.getCollection("IndexedBook").listIndices().asScala.map(_.getFields.getFieldNames.asScala.toList)
    assertTrue(indexedFields.exists(_ == List("title", "pages")))

  private def saveNycAndBoston(): Unit =
    indexedBookRepository.saveAll(List(located("NYC Guide", nyc), located("Boston Guide", boston)).asJava)

  private def located(title: String, location: Geometry): IndexedBook =
    val book = IndexedBook(title, 100)
    book.location = location
    book

  private def titles(books: List[IndexedBook]): List[String] = books.map(_.title)
