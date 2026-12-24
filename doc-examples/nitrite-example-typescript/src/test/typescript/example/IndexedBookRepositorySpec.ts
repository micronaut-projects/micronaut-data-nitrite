import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { AfterEach, Assertions, Test } from "java:org.junit.jupiter.api";
import { Coordinate, Geometry, GeometryFactory } from "java:org.locationtech.jts.geom";
import { createLocation } from "./GeometryTypesExample";
import { IndexedBook } from "./IndexedBook";
import { IndexedBookRepository } from "./IndexedBookRepository";
import { IntersectsExample, SpatialExample, WithinExample } from "./SpatialExample";

@MicronautTest({ transactional: false })
export class IndexedBookRepositorySpec {
    @Inject repository!: IndexedBookRepository;
    @Inject nearExample!: SpatialExample;
    @Inject withinExample!: WithinExample;
    @Inject intersectsExample!: IntersectsExample;

    @AfterEach
    async cleanup(): Promise<void> {
        await this.repository.deleteAll();
    }

    // tag::derived-spatial-usage[]
    @Test
    async testDerivedSpatialQueries(): Promise<void> {
        const factory = new GeometryFactory();
        const nyc = factory.createPoint(new Coordinate(-74.0060, 40.7128));
        const boston = factory.createPoint(new Coordinate(-71.0589, 42.3601));
        const nycBook = new IndexedBook("NYC Guide", 100);
        nycBook.location = nyc;
        const bostonBook = new IndexedBook("Boston Guide", 80);
        bostonBook.location = boston;
        await this.repository.saveAll([nycBook, bostonBook]);

        const nycBox = factory.createPolygon([
            new Coordinate(-74.5, 40.5),
            new Coordinate(-73.5, 40.5),
            new Coordinate(-73.5, 41.0),
            new Coordinate(-74.5, 41.0),
            new Coordinate(-74.5, 40.5)
        ]);
        const crossingNyc = factory.createLineString([
            new Coordinate(-75.0, 40.0),
            nyc.getCoordinate()
        ]);

        Assertions.assertTrue(this.repository.findByLocationNear(nyc, 0.5).some(book => book.title === "NYC Guide"));
        Assertions.assertEquals(1, this.repository.findByLocationGeoWithin(nycBox).length);
        Assertions.assertTrue(this.repository.findByLocationGeoIntersects(crossingNyc).some(book => book.title === "NYC Guide"));
    }
    // end::derived-spatial-usage[]

    @Test
    async testExamples(): Promise<void> {
        const maine = new GeometryFactory().createPoint(new Coordinate(-69.0, 45.0));
        await this.repository.saveAll([located("Maine Guide", maine), located("NYC Guide", createLocation())]);

        // New York is about 600 km from there
        Assertions.assertEquals("Maine Guide", titles(this.nearExample.findNearMaine()));
        Assertions.assertEquals("Maine Guide", titles(this.repository.findByLocationNearQuery(maine, 100000)));
        Assertions.assertEquals("Maine Guide,NYC Guide", titles(this.repository.findByLocationNear(maine, 1000000)));
        Assertions.assertEquals("Maine Guide", titles(this.withinExample.findInMaine()));
        Assertions.assertEquals("Maine Guide", titles(this.intersectsExample.findOnLine()));
    }

    @Test
    async testFullTextSearch(): Promise<void> {
        const book = new IndexedBook("NYC Guide", 100);
        book.description = "A comprehensive guide to New York City attractions and restaurants";
        await this.repository.save(book);

        Assertions.assertEquals("NYC Guide", titles(this.repository.searchByDescription("New York")));
    }
}

function located(title: string, location: Geometry): IndexedBook {
    const book = new IndexedBook(title, 100);
    book.location = location;
    return book;
}

function titles(books: IndexedBook[]): string {
    return books.map(book => book.title).sort().join();
}
