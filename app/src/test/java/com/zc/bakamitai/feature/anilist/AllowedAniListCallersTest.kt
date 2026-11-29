package com.zc.bakamitai.feature.anilist

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Only the screens a user is looking at reach the AniList network (docs/9-anilist.md §4.1): Details refreshes the
 * details, the Cast screen loads its pages, and the four list screens resolve their visible titles. No worker,
 * notifier, backup class or other ViewModel imports those use cases, the repository or the service.
 */
class AllowedAniListCallersTest {

    private val root = File("src/main/java/com/zc/bakamitai")

    private val allowed = mapOf(
        "RefreshAniListMediaUseCase" to setOf("DetailsViewModel.kt"),
        "GetCastPageUseCase" to setOf("CastViewModel.kt"),
        "ResolveVisibleTitlesUseCase" to setOf(
            "HomeViewModel.kt",
            "ScheduleViewModel.kt",
            "AllShowsViewModel.kt",
            "BookmarksViewModel.kt",
        ),
    )

    /** The files outside `feature/anilist` that import [name]. */
    private fun importersOf(name: String): Set<String> = root.walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .filterNot { it.invariantSeparatorsPath.contains("/feature/anilist/") }
        .filter { file -> file.readLines().any { it.startsWith("import ") && it.endsWith(".$name") } }
        .map { it.name }
        .toSet()

    @Test
    fun `the sources are where the test looks`() {
        assertTrue(root.isDirectory, "run from the app module: ${root.absolutePath}")
    }

    @Test
    fun `each network use case is imported only by its screens`() {
        allowed.forEach { (useCase, screens) ->
            assertEquals(screens, importersOf(useCase), useCase)
        }
    }

    @Test
    fun `nothing outside the feature imports the repository or the service`() {
        assertEquals(emptySet(), importersOf("AniListRepository"))
        assertEquals(emptySet(), importersOf("AniListService"))
        assertEquals(emptySet(), importersOf("AniListRateLimiter"))
    }
}
