package example

import java.time.Instant

/** The usage examples of the guide, run by `UsageExamplesTest`. */
class VersionedBookExample:

  // tag::optimistic-locking-usage[]
  def updateWithOptimisticLocking(bookRepository: VersionedBookRepository, id: String): Unit =
    bookRepository.findById(id).ifPresent { book =>
      book.title = "Updated Title"
      bookRepository.update(book) // Throws OptimisticLockException if version mismatch
    }
  // end::optimistic-locking-usage[]

  // tag::save-versioned-new[]
  def saveNewVersionedBook(bookRepository: VersionedBookRepository): VersionedBook =
    val newBook = VersionedBook("New Title")
    bookRepository.save(newBook) // <1>
  // end::save-versioned-new[]

  // tag::save-versioned-existing[]
  def saveExistingVersionedBook(bookRepository: VersionedBookRepository, id: String): Unit =
    bookRepository.findById(id).ifPresent { book =>
      book.title = "Updated Title"
      bookRepository.save(book) // <1>
    }
  // end::save-versioned-existing[]

  // tag::partial-update-version[]
  def partialUpdateWithVersion(bookRepository: VersionedBookRepository, id: String, currentVersion: Long): Unit =
    // The version parameter must match the current version in the database
    bookRepository.updateTitle(id, "New Title", currentVersion)
  // end::partial-update-version[]

  // tag::partial-delete-version[]
  def partialDeleteWithVersion(bookRepository: VersionedBookRepository, id: String, currentVersion: Long): Unit =
    // Delete with version check
    bookRepository.delete(id, currentVersion)
  // end::partial-delete-version[]

  // tag::temporal-version-update[]
  def temporalVersionUpdate(
    bookRepository: VersionedBookTemporalRepository,
    id: String,
    currentVersion: Instant
  ): Unit =
    // The version parameter must match the current version in the database
    bookRepository.updateTitle(id, "New Title", currentVersion)
  // end::temporal-version-update[]
