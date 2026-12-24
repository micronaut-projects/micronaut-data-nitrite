package example

import jakarta.inject.Singleton

// tag::join-fetch[]
import scala.jdk.CollectionConverters.*

// end::join-fetch[]
// tag::join-usage[]
import scala.jdk.OptionConverters.*

// end::join-usage[]

/** The usage examples of the guide, run by `UsageExamplesTest`. */
@Singleton
class AuthorRepositoryExample(authorRepository: AuthorRepository):

  // tag::join-usage[]
  def joinUsage(): Unit =
    // Books will be populated (eager loading via @Join on findById)
    val author = authorRepository.findById("1").toScala

    // Books will be populated (eager loading via @Join on searchByName)
    val authorWithBooks = authorRepository.searchByName("Stephen King").toScala
  // end::join-usage[]

  // tag::join-fetch[]
  def fetchOneToMany(): Unit =
    // findAll() has @Join("books") so each author's books are eagerly loaded
    val authors = authorRepository.findAll().asScala

    for
      author <- authors
      book <- author.books.asScala
    do println(s"${author.name}: ${book.title}")
  // end::join-fetch[]
