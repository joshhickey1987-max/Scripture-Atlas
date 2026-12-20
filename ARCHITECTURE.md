# Architecture

The app uses one Android Gradle module with Kotlin and Jetpack Compose. Five destinations share one passage address model. The reader persists the current address and returns to the selected verse after opening a related passage.

The content importer creates an immutable SQLite asset. First launch copies it atomically to a versioned private file. Read-only content queries and the writable personal SQLite database use separate files. Android SharedPreferences stores reader settings and reading-plan completion.

Chapter queries use the canonical verse index. Scripture search uses FTS4. Cross-references use validated verse IDs, preserve the phrase anchor, and store each contiguous destination span separately. A precomputed directed book matrix drives the bounded book graph and breadth-first path search.

The initial implementation uses Android SQLite APIs. Room integration and a future content-package update workflow remain pending. Historical and thematic content currently ships as curated typed Kotlin records. See PRODUCT_SPEC.md for the target data model.

## Upgrade navigation

Explore includes full-screen atlas, timeline and book-network routes. Their controls use a Compose saveable-state holder when navigating into Scripture. Compare uses the existing reader and tracks the original edition and address in its Back stack. The atlas loads a local geographic package through an I/O coroutine. The comparison studio queries local edition rows and calculates word differences against BSB using longest common subsequence.
