# 9. AniList enrichment

> **Status:** Built — every step done and verified except on a device (the instrumented tests compile but weren't run; see §11) · **Design:** none (planned from the owner's requirements, 2026-11-28; no Figma or Sketch link) · **Planned:** 2026-11-28
> **Spec:** [context.md §3.5](context.md#35-details), [§3.6](context.md#36-settings), [§5](context.md#5-local-persistence) · **API:** [anilist-api.md](anilist-api.md) (new; **unverified**, the sandbox could not reach anilist.co), [api.md §7](api.md#7-client-guidelines)
> **Depends on:** [4-details.md](4-details.md), [5-bookmarks.md](5-bookmarks.md), [6-settings.md](6-settings.md), [7-backup.md](7-backup.md); touches [1-home.md](1-home.md), [2-schedule.md](2-schedule.md), [3-shows.md](3-shows.md)

## 1. Summary

SubsPlease stays the source of the show list, covers and downloads. **AniList** (read-only GraphQL, no sign-in, no list sync) adds the facts SubsPlease lacks: romaji / English / native titles, synopsis, score, genres, studios, format, episode count, status, next airing episode, staff, and characters with their Japanese and English voice actors.

- **When data is fetched (owner's revision, 2026-11-28):** three triggers, nothing else. (1) The **full details** query only when the user opens a show's **Details**. (2) The **Cast screen's** extra pages when the user scrolls there. (3) A **light title resolution** for the shows a list screen (Home, Schedule, All Shows, Bookmarks) is showing, **only while *English titles* is on**: the visible items plus a lookahead of 10, debounced from the scroll position, batched 10 per request. There is **no whole-schedule prefetch**, no background job and no worker request: notifications, backups and workers read the Room cache and never touch the network.
- **How a show is matched:** SubsPlease gives only `slug`, `sid` and title, so a show is matched by an AniList search (type ANIME), scored with season and year hints parsed from the title (so "Re:Zero S3" doesn't land on season 2), and stored `slug -> id` **permanently** in Room together with its three titles. The match comes from the list pass (batched, light) or, for a show never listed, from the first Details open (single search). Details **reuses the stored id** and skips the search.
- **Caching (Room):** show details 7 days, airing status and next episode 1 day (only for shows still airing, so finished shows cost no extra request), a failed match ("no AniList entry") 7 days. Stale data is shown when offline or when a refresh fails.
- **Requests:** Details: at most one search (only when the show was never matched) plus one details query, none while the cache is fresh. Lists: one batched query per up to 10 unresolved shows. Every AniList request goes through one limiter (serialized, burst of 2, one per 2 s, honors `429 Retry-After`); Details and Cast requests have priority over list batches.
- **Settings:** a new *English titles* switch (default off) in the Appearance section. It chooses which cached title is displayed, in Home, Schedule, All Shows, Bookmarks, Details and notifications, **and it gates the list resolution** (off: no list request at all; switched on: the visible window is resolved at once). Details data is fetched whichever way it is set. A show without a cached match, or with no English title, keeps its SubsPlease title.
- **Why resolve only when the toggle is on (decision):** with it off nothing reads the resolved titles, so every list request would be spent for no visible effect, and AniList's limit is shared by everything the user does. The price is a short delay after switching it on (one batch per ~10 shows, about a second for the visible window; titles pop in as batches finish, the SubsPlease title shows meanwhile). Resolving regardless would also fill the cache for a later switch-on, but costs requests for every user who never uses the feature.
- **Details redesign:** a tab row under the hero, **Info | Cast & Staff | Episodes** (the existing downloads). Info shows every fetched field; Cast & Staff shows 8 characters (with Japanese and English voice actors) and 6 staff, and a **See all** button that pushes the **Cast screen** (every character, loaded 25 at a time as the user scrolls).
- **Backup:** the `english_titles` setting is saved and restored. The AniList cache is **excluded** (it is derived data, re-fetched on demand).

Out of scope: AniList sign-in, mutations, list sync, a manual "fix the match" screen, full staff list, trailer or banner images, recommendations, reviews, resolving shows nobody scrolled to (no whole-schedule or whole-catalogue prefetch), and any background or timer-driven refresh. Entry points: the Details tabs (every card and row already opens Details), Details' **See all**, and Settings' new switch.

## 2. Design breakdown

**There is no design.** Every item below is "Not in design" and a **(proposed)** Material 3 / DESIGN.md ("Obsidian Signal") default. Reused patterns: [4-details.md §2](4-details.md#2-design-breakdown) (hero, cards, section headers), [6-settings.md](6-settings.md) (switch row). Tokens: only `MaterialTheme` roles, `BakaMitaiTheme.spacing` and `extendedColors`; no hardcoded colors, sizes or fonts.

### 2.1 Details with tabs (modify, node: none)

- **Layout (proposed):** one `LazyColumn` as today: hero (cover, title, Bookmark button), then a sticky **`PrimaryTabRow`** (`stickyHeader`), then the selected tab's items. The hero, top bar, share, open-in-web and pull-to-refresh are unchanged. On medium and expanded windows the column keeps `centeredContentPadding` (720 dp). Switching tabs scrolls to the tab row when the list was scrolled past it, so the new tab starts at its top; each tab is plain content swapped with `AnimatedContent` (no pager: it fights the `LazyColumn` and pull-to-refresh).
- **Components:** `PrimaryTabRow` + `Tab` (`DetailsTabsView`, labels `labelLarge`; indicator and selected text `primary`, unselected `onSurfaceVariant`; container `surface`). Tabs, in this order: *Info*, *Cast & Staff*, *Episodes*. The default tab is **Info** (owner's order; open question Q3).
- **States:** the tab row is static text, so it is always real, even while the page loads. The existing full-screen skeleton (hero) is unchanged. Under the tab row each tab has its own loading, empty and error state (below).
- **Accessibility:** the tab row is announced by Material (selected state); each tab has a 48 dp touch target.

### 2.2 Info tab (new)

Stack, top to bottom, inside the column:

1. **Titles card** (`TitlesCardView`): Romaji, English, Native, each a label (`labelSmall`, uppercase, `onSurfaceVariant`) over the value (`bodyLarge`, `onSurface`); a null title's row is omitted. Always shows all three, whatever the *English titles* setting says.
2. **Key facts card** (`MediaInfoCardView`, `surfaceContainerLow`, `shapes.medium`): rows of *Score* (`Icons.Filled.Star` 18 dp in `tertiary`, "78%"), *Format* ("TV"), *Status* (a pill: RELEASING in the Airing-badge style of DESIGN.md, other values `surfaceContainerHigh`), *Episodes* ("12", or "?" when unknown), *Season* ("Fall 2026"), *Studios* (comma-separated). A null value drops its row.
3. **Next episode row** (`NextEpisodeRowView`, only when `nextAiring` is in the future): `Icons.Outlined.Schedule`, "Episode 9", then the day name and the time as a `UiText.TimeValue` (device zone, honors the *Time format* setting).
4. **Synopsis** (the existing `SynopsisCardView`): AniList's synopsis when there is one, otherwise SubsPlease's. Same collapse (3 lines) and toggle.
5. **Genres** (`GenrePillsView`): a `FlowRow` of read-only pills (`CircleShape`, `surfaceContainerHigh`, `labelMedium`).
6. **Attribution** (`AniListAttributionView`): "Data from AniList" (`bodySmall`, `onSurfaceVariant`) and an **Open on AniList** `TextButton` (`Icons.AutoMirrored.Outlined.OpenInNew`) that opens `siteUrl` through `Context.openLink`.

- **Loading (no cache):** one `SkeletonView` mirroring the stack above (`InfoTabSkeletonView`: a three-row titles card, a five-row facts card, three synopsis lines, five pill blocks); the attribution is static, so it stays real.
- **Refreshing with a cache:** the cached content shows, no indicator (the Details pull-to-refresh already shows its own).
- **No AniList match:** the SubsPlease synopsis card (as before) and, under it, an `EmptyStateView` ("No more details yet"; icon `Icons.Outlined.SearchOff`).
- **Error (no cache):** the existing `ErrorView` with Retry under the tab row (the SubsPlease header stays). With a cache, a failed refresh is a snackbar (`DetailsEffect.ShowError`) and the cache stays.

### 2.3 Cast & Staff tab (new)

- **Characters section:** header "Characters" (`headlineSmall`, as the Downloads header) with a trailing **See all** `TextButton` (shown only when AniList has more than the 8 shown). Then up to 8 `CharacterRowView`s.
- **`CharacterRowView`** (`surfaceContainerLow`, `shapes.medium`, `spacing.md` padding): `PersonAvatarView` (56 dp circle, Coil, person-icon placeholder), then the character's name (`titleMedium`, 2 lines) over the role label (`labelSmall`, uppercase Space Grotesk: MAIN / SUPPORTING / BACKGROUND, `primary` for MAIN), and on the trailing side up to two `VoiceActorLineView`s: a `JP` / `EN` pill (`labelSmall`) and the actor's name (`bodySmall`, 1 line). A character with no actor for a language omits that line.
- **Staff section:** header "Staff", up to 6 `StaffRowView`s: `PersonAvatarView`, name (`titleMedium`), role (`bodySmall`, `onSurfaceVariant`, 2 lines). No See all (Q6).
- **Skeleton:** `CastTabSkeletonView`: both headers real, 4 `CharacterRowSkeletonView`s and 3 `StaffRowSkeletonView`s in one `SkeletonView`.
- **Empty / no match:** `EmptyStateView` ("No cast information yet"). **Error:** `ErrorView` with Retry.
- **Accessibility:** each row is `semantics(mergeDescendants = true)` reading "Subaru Natsuki, main character. Japanese voice: ... English voice: ...". Avatars are decorative (`contentDescription = null`). See all is a 48 dp button.

### 2.4 Episodes tab (existing)

The current Downloads header, groups and episode rows move under this tab unchanged ([4-details.md §2.5-2.7](4-details.md#25-downloads-header-and-groups)). Its loading, empty and error states, the 52-episode note and the expand state are unchanged.

### 2.5 Cast screen (new pushed screen, `feature/details/cast/`)

- **Layout:** `Scaffold` with a `TopAppBar` (back arrow; title "Cast", subtitle the show's displayed title, `bodySmall`), then the characters in a `LazyColumn` (compact) or `LazyVerticalGrid(GridCells.Adaptive(minSize = 360.dp))` from medium width, centered to 720 dp / filling the grid on expanded. It covers the tabs (pushed on the app back stack), like Details.
- **Rows:** the same `CharacterRowView` as the tab.
- **Loading (first page):** `CastScreenSkeleton` (private in the Screen file): the real top bar, one `SkeletonView` with 8 `CharacterRowSkeletonView`s, scrolling disabled. Page 1 is almost always in the cache (it came with Details), so it shows for a frame or not at all.
- **Pagination:** the next page loads when the last visible item is within 5 of the end. While it loads, 3 `CharacterRowSkeletonView`s sit at the end of the list inside their own `SkeletonView`. If it fails, a footer row ("Couldn't load more" + **Retry**, the `ErrorView` text) replaces the skeletons; the loaded rows stay. After the last page, nothing is shown.
- **Errors:** page 1 failing with nothing cached is the full-screen `ErrorView` with Retry. Empty cast: `EmptyStateView`.
- **No pull-to-refresh** (the Details refresh refetches page 1; Q8).

### 2.6 Settings: English titles (modify)

A switch row at the bottom of the **APPEARANCE** card (below *Theme*): `Icons.Outlined.Translate`, title "English titles", supporting text "Show English titles where AniList has them. Other shows keep their SubsPlease title." Same structure as the alerts row: the whole row toggles (`Role.Switch`). Loading: a `SwitchPreferenceSkeletonView` inside the Appearance section's existing `SkeletonView`. A failed save is the usual snackbar.

### 2.7 Theming, icons, accessibility summary

- **Roles:** cards `surfaceContainerLow` + `shapes.medium`; pills `surfaceContainerHigh`; role MAIN `primary`; score star `tertiary`; links `secondary`. Type: titles `titleMedium`, labels `labelSmall` / `labelMedium` (uppercase, Space Grotesk via the theme), body `bodyMedium`. Light and dark come from the theme; nothing is hardcoded.
- **Icons:** `Star`, `Schedule`, `Translate`, `Person` (avatar placeholder), `SearchOff`, `AutoMirrored.Outlined.OpenInNew`, `AutoMirrored.Filled.ArrowBack`.
- **Dimensions** as private `Dp` constants per component file (`AvatarSize = 56.dp`, `CastGridMinWidth = 360.dp`), counts as private consts (`CHARACTER_PREVIEW_COUNT = 8`, `STAFF_PREVIEW_COUNT = 6`, `LOAD_MORE_THRESHOLD = 5`).

## 3. Design vs. spec

| Item | Design | docs/context.md | Recommendation |
|---|---|---|---|
| Data sources | none | §1 "all anime data comes from subsplease.org"; "read-only client of SubsPlease" | Add AniList as a second, **read-only enrichment** source; update §1 and add `docs/anilist-api.md` to the intro. SubsPlease stays the catalogue and the downloads. |
| Details layout | none | §3.5: one scroll page: cover, title, bookmark, synopsis, downloads | Replace with the three tabs; update §3.5 (synopsis moves to Info, downloads to Episodes). |
| Details synopsis | none | §3.5: SubsPlease synopsis, "No synopsis yet." | AniList's synopsis wins when matched; fall back to SubsPlease's, then to the existing empty text. |
| Settings list | none | §3.6 table lists five preferences | Add *English titles* (default off); update §3.6 and §5's key list (`english_titles`). |
| Backup contents | none | §3.6 and [7-backup.md §4.1](7-backup.md#41-backup-file-format-version-1): five settings | Add `english_titles` (additive, format version stays 1). The AniList cache is **not** backed up (§4.6). |
| Persistence | none | §5: DataStore for settings, one Room database `bookmarks.db` | Add a second Room database `anilist.db` (own feature store, `tech-stack` §6); bookmarks.db is untouched, so no migration there. |
| Feature breakdown | none | §6: features `home` ... `settings` | Add `anilist` (data + domain, no screen) and the `details/cast` sub-feature; update §6. |
| `common/` | none | §6: shared code list | Add `TitleOverrides`, `ShowTitleRepository`, `ObserveTitleOverridesUseCase`, `GetTitleOverridesUseCase`. |
| Request policy | none | [api.md §7](api.md#7-client-guidelines): "no polling and no background sync" (SubsPlease) | Same rule for AniList: fetch on Details open and on the user's scroll only (no timers, no workers). The list pass is scroll-driven and toggle-gated. Add a pointer in api.md §7. |
| Package structure | none | `structure` §1: every feature has `data`, `domain`, `di` **and** `presentation` | `feature/anilist` has no screen, so no `presentation/`. Update the `structure` skill first ("a feature with no screen may omit `presentation`"), otherwise move the use cases and data into `feature/details` and let the other features import `details.domain` (worse: five features would depend on Details). Q1. |
| Bookmarks sort by title | none | §3.4 "Title A-Z" | Sort by the **displayed** title (Q5). |
| All Shows order | none | §3.3 sorted and grouped by title | Keep sorting and sections by the SubsPlease title; only the displayed text changes and search matches both (Q4). |
| Notification titles | none | §3.7 | The show's displayed title at the time of posting; notifications already posted keep theirs. |

## 4. Data

### 4.1 Endpoints and request budget

Details: [anilist-api.md](anilist-api.md). The app sends:

| Request | When | Count |
|---|---|---|
| **Batched title search** ([§3.4](anilist-api.md#34-batched-light-search-list-screens)) | A list screen's visible window plus 10, **English titles on**, for slugs with no `anilist_match` row or a "no match" row past its `retry_after` ([§4.8](#48-list-title-resolution)) | 1 per up to 10 slugs, at most 3 per pass (25 slugs); low priority |
| Search ([§3.1](anilist-api.md#31-candidate-search)) | Details open, **no `anilist_match` row** (a show never listed, or listed with the toggle off), or a "no match" row past its `retry_after`, or pull-to-refresh on a "no match" show | 1; one more only with a distinct fallback query when the first finds no accepted candidate (Q9). Cached whatever the result. |
| Details ([§3.2](anilist-api.md#32-show-details-one-request-everything)) | Details open, **cache missing or stale** ([§4.5](#45-caching-and-refresh)), or pull-to-refresh (at most once a minute per show) | 1 |
| Characters page ([§3.3](anilist-api.md#33-one-page-of-characters-cast-screen-pages-2-and-later)) | Cast screen, page 2 and later, cache missing or older than 7 days | 1 per page |

A first open of a never-matched show costs 2 requests, of a show the list pass already matched 1 (details only), a repeat open inside the TTL 0, a repeat open of an airing show after a day 1. Nothing else in the app ever calls AniList. `AniListService` is injected only into `AniListRepositoryImpl`, and only three use cases reach its network methods: `RefreshAniListMediaUseCase` (called by `DetailsViewModel`), `GetCastPageUseCase` (`CastViewModel`) and `ResolveVisibleTitlesUseCase` (`HomeViewModel`, `ScheduleViewModel`, `AllShowsViewModel`, `BookmarksViewModel`). A test asserts that no other ViewModel, worker or notifier injects them or the repository.

**Budget examples** (toggle on, 10 per batch, cold cache): Home's one screen of today's shows, about 1 request; the 57-show weekly Schedule scrolled end to end, at most 6 over the whole week; All Shows scrolled to the end, at most 126 over several minutes (the user paces it, the limiter spaces it at 30 per minute); Bookmarks, 1 per 10 saved shows. A resolved show, a "no match" inside its 7 days, and anything the user never scrolled to cost 0.

### 4.2 Matching a show to AniList

Pure domain code, unit tested with a table of titles.

**Hints** (`ParseTitleHintsUseCase`, `TitleHints(searchTitle, seasonNumber, year, format)`): from the SubsPlease page title (not the slug):

| Pattern (case-insensitive, at the end or in parentheses) | Hint | Removed from the search text |
|---|---|---|
| `S3`, `S 3`, `Season 3`, `3rd Season`, `3rd`, `Third Season` | `seasonNumber = 3` | yes |
| trailing Roman numeral `II`-`V` ("Mob Psycho 100 III") | season 2-5 | yes |
| `(2019)`, `[2019]`, a trailing 4-digit year 1960-2100 | `year = 2019` | yes |
| `Part 2`, `Cour 2` | none (a cour is not a season) | yes |
| `Movie`, `The Movie` | `format = MOVIE` | no |
| `OVA`, `OAD`, `Special`, `SP` | `format = OVA` / `SPECIAL` | no |

`searchTitle` = the title with those markers removed, whitespace collapsed ("Re:Zero kara Hajimeru Isekai Seikatsu S3" gives `searchTitle = "Re:Zero kara Hajimeru Isekai Seikatsu"`, season 3). The marker parser is also applied to each candidate's titles and synonyms to find its own season marker.

**Normalization** (`normalize`): lowercase, Unicode NFKD, drop diacritics and everything that is not a letter or digit (keeping CJK), collapse spaces. Curly and straight apostrophes and en dash vs hyphen therefore compare equal (the SubsPlease page titles differ from its JSON titles, [api.md §4.2](api.md#42-show-page)).

**Score** (`ScoreMatchCandidatesUseCase`, additive, clamped to 0..1; **starting values, to be tuned on real fixtures**):

| Term | Value |
|---|---|
| Title similarity: the best over the candidate's romaji, English, native and synonyms of `0.6 x similarity(normalize(searchTitle), normalize(candidateTitle))`, similarity = 1.0 for equal strings, else the Dice coefficient on character bigrams | 0 to 0.60 |
| Season hint N, candidate marker N | +0.30 |
| Season hint N, candidate marker M different from N | -0.40 |
| Season hint N > 1, candidate with no marker | -0.20, unless ordinal fallback: the candidates with no marker and format TV are ordered by `startDate`; if the hint is N and the candidate is the Nth, +0.20 instead |
| No season hint, candidate marker above 1 | -0.25 |
| Year hint equals `seasonYear` or `startDate.year` / differs | +0.25 / -0.25 |
| Format hint MOVIE: candidate MOVIE / other | +0.15 / -0.30 |
| No format hint: candidate MOVIE, SPECIAL, OVA or MUSIC | -0.20 |
| Candidate status RELEASING | +0.05 |

**Decision** (`ResolveAniListMatchUseCase`): take the best candidate; accept it when `score >= 0.50` **and** (`score - runnerUpScore >= 0.05` or `score >= 0.75`). Otherwise the show is **not matched** (a wrong season is worse than no data). The result is saved either way: `saveMatch` or `saveNoMatch` (retried after 7 days, or on pull-to-refresh). There is no UI to fix a wrong match (Q7).

### 4.3 Local data

**Room**, a new database `anilist.db` (`feature/anilist/data/local/AniListDatabase.kt`, `exportSchema = true`, version **1**). It is a new file, so there is **no migration**; `bookmarks.db` is unchanged. The first build writes `app/schemas/com.zc.bakamitai.feature.anilist.data.local.AniListDatabase/1.json`, which is committed. Later changes bump the version with an `AutoMigration` and a `MigrationTestHelper` test (`tech-stack` §6). No destructive fallback. Primitives only, no `TypeConverter`s.

| Table / entity | Columns | Notes |
|---|---|---|
| `anilist_match` / `AniListMatchEntity` (the **title mapping table**) | `slug` TEXT PK, `anilist_id` INTEGER null, `mal_id` INTEGER null, `title_romaji`, `title_english`, `title_native` TEXT null, `score` REAL null, `resolved_at` INTEGER (epoch ms), `retry_after` INTEGER null (epoch ms) | The **permanent** `slug -> id + titles` mapping, written by the list pass and by Details (which refreshes the titles with the details). `anilist_id` null means "searched, no accepted candidate"; only such a row has a `retry_after` (`resolved_at + 7 days`), after which a list pass or Details may search again. A matched row never expires. The title overlay reads only this table. |
| `anilist_media` / `AniListMediaEntity` | `id` INTEGER PK, `fetched_at` INTEGER, `payload` TEXT | `payload` is the response's `Media` (without `characters`) as JSON through `appJson`, decoded to `MediaDTO`. A payload that fails to decode counts as a missing row. A match row without a media row is the `Pending` entry: matched by the list pass, details not fetched yet. |
| `anilist_cast_page` / `AniListCastPageEntity` | `media_id` INTEGER, `page` INTEGER (composite PK), `has_next_page` INTEGER, `fetched_at` INTEGER, `payload` TEXT | One page of 25 characters (`CharacterConnectionDTO` as JSON). Page 1 is written with the details, in the same transaction. |

`AniListDao` (an `abstract class`): `observeMatch(slug)`, `observeMedia(id)`, `observeCastPage(id, 1)`, `getMatch`, `getMedia`, `getCastPage`; `observeTitleRows()` (`SELECT slug, title_english FROM anilist_match WHERE title_english IS NOT NULL`, as `AniListTitleRow(slug, titleEnglish)`, not an entity); `getMatches(slugs)` (one query for a window, chunked under SQLite's variable limit); `@Transaction` `saveMedia(entity, firstCastPage, titles)` (replaces the media row, updates the match row's titles, deletes that media's other cast pages, upserts page 1: the pages after 1 may have shifted); `@Transaction` `upsertMatches(entities)` (one batch's results); `saveCastPage`, `upsertMatch`. No row is deleted otherwise: one row per show the user listed or opened (at most the catalogue, about 1,300 small rows), so no eviction in v1.

**DataStore:** one new key in the `settings` store: `english_titles` (Boolean, default `false`), through `SettingsLocalDataSource` / `AppSettings.englishTitles`.

### 4.4 Rate limiter

`feature/anilist/data/remote/AniListRateLimiter.kt` (`@Single`), the only code that sends AniList requests:

- **Serialized:** one `Mutex`; `run(priority, block)` holds it for the request, so requests never overlap and wait in order.
- **Priority:** `HIGH` (Details, Cast: a user is waiting) and `LOW` (the list pass). A `LOW` call yields (re-checks every 100 ms) while a `HIGH` call is waiting, so opening Details never queues behind list batches, and a `LOW` call that finds `blockedUntil` in the future fails fast (the list pass retries on a later scroll).
- **Pacing (changed after the live check, §11):** AniList counts points, one per top-level field, so `run(priority, cost, block)` charges a batch its title count. The limiter keeps the points spent in a sliding 60 s window under `POINTS_PER_WINDOW = 30`, lowers its count to the server's `X-RateLimit-Remaining`, and makes `LOW` calls leave `LOW_RESERVE = 4` points (a first Details open costs 2). A `HIGH` call waits for points at most `INLINE_WAIT`, else fails with `RateLimited`; a `LOW` call waits outside the lock. Time is an injected `kotlin.time.TimeSource` (tests use virtual time).
- **429 / `X-RateLimit-Remaining: 0`:** read `Retry-After` (seconds, default 60). Set `blockedUntil = now + max(retryAfter, backoff)`, where `backoff` doubles per consecutive 429 from 5 s up to 60 s and resets on a success. If the wait is `<= INLINE_WAIT = 5 s`, wait it out and retry **once**; otherwise throw `DomainError.RateLimited` immediately. While `blockedUntil` is in the future, every call fails fast with `RateLimited` (no queueing, no wasted request); Details then shows the cache or its Retry.
- **Other failures:** no automatic retry (5xx, timeouts, network): the user's Retry is the retry.
- **Cancellation:** a cancelled caller releases the mutex. Writing a received response to Room runs in `withContext(NonCancellable)`, so leaving Details (or scrolling away from a list window, which cancels the pass) right after the response arrives doesn't waste the request.

### 4.5 Caching and refresh

`AniListCachePolicy` (pure, `domain/model/`): `DETAILS_TTL = 7 days`, `AIRING_TTL = 1 day`, `NO_MATCH_TTL = 7 days`, `FORCE_REFRESH_COOLDOWN = 1 minute`.

| Entry state | Open Details | Pull-to-refresh |
|---|---|---|
| Unknown (no match row) | search, then details | same |
| Pending (matched, no details cached: by the list pass, or an earlier details call failed) | details only (the stored id is reused, no search) | details |
| Matched, `age < 7 days`, finished / cancelled show | nothing | details, unless fetched in the last minute |
| Matched, `age < 1 day`, airing / not yet released / hiatus show | nothing | details, unless fetched in the last minute |
| Matched, `age >= 1 day`, airing / not yet released / hiatus | details (the same one request, titles and cast refresh with it) | details |
| Matched, `age >= 7 days` | details | details |
| NoMatch, `now < retry_after` | nothing | search again |
| NoMatch, `now >= retry_after` | search again | search again |

A failed refresh keeps and shows what is cached (stale-while-error). A cached `nextAiringEpisode` in the past is hidden. Details' pull-to-refresh refreshes AniList **without awaiting it** (the spinner follows SubsPlease only, so it never waits on the limiter).

### 4.6 Backup and restore

- `english_titles` becomes the sixth setting of the backup file: `BackupSettingsDTO.englishTitles` (`@SerialName("english_titles")`, nullable). The format stays **version 1**: the field is additive, an older file restores it as the default (`false`, [7-backup.md §4.3](7-backup.md#43-restore-rules) rule), an older app ignores it (`ignoreUnknownKeys`).
- **The AniList cache is excluded** from backups (manual and automatic): it is not user-made, can be several MB, and re-derives itself the next time each show is opened. After a restore, restored bookmarks show their SubsPlease titles until their Details are opened.
- **Android Auto Backup also excludes it:** add `anilist.db`, `anilist.db-wal` and `anilist.db-shm` to the `<exclude domain="database" …/>` entries of `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` (read both first; keep what exists). A restored device would otherwise get an old cache whose `fetched_at` says it is fresh.
- Restore never touches `anilist.db`.

### 4.7 Title overlay (every screen that shows a title)

`ObserveTitleOverridesUseCase` combines the settings flow with the cached titles and emits a `TitleOverrides(isEnabled, titles: Map<ShowSlug, String>)`:

- *English titles* **off** -> an empty map (every screen shows what it shows today).
- **On** -> `slug -> English title` for every matched show whose English title is non-blank.

`TitleOverrides` also carries `isEnabled: Boolean` (the switch), which the list pass uses. Screens call `overrides.titleFor(slug, fallback)`. Lookup is by slug in the cached map, so rendering a title never makes a request; the list pass ([§4.8](#48-list-title-resolution)) is what fills the map. `TitleOverrides` is distinct-until-changed, so a details refresh that changes nothing visible doesn't re-render lists. Read failures of the cache (`SQLiteException`) degrade to an empty map (the overlay is cosmetic; the exception to `best-practices` §4.3 is deliberate and tested).

### 4.8 List title resolution

**Trigger (shared scroll hook).** `common/ui/util/ReportVisibleSlugs.kt` (new) observes a lazy list or grid and reports which shows are on screen plus a lookahead:

```kotlin
@Composable fun ReportVisibleSlugs(state: LazyListState, slugAt: (Int) -> String?, onSlugs: (List<String>) -> Unit,
    lookahead: Int = VISIBLE_LOOKAHEAD /* 10 */, debounce: Duration = 400.milliseconds)
@Composable fun ReportVisibleSlugs(state: LazyGridState, slugAt: (Int) -> String?, onSlugs: (List<String>) -> Unit, … same)
```

Inside: `LaunchedEffect(state) { snapshotFlow { first visible index to (last visible index, total item count) }.debounce(debounce).distinctUntilChanged().collect { (first, last, total) -> onSlugs((first until min(total, last + 1 + lookahead)).mapNotNull(slugAt).distinct()) } }` (the list and grid versions differ only in reading `layoutInfo.visibleItemsInfo`). The state read is inside `snapshotFlow`, so scrolling never recomposes the screen. `slugAt(index)` is the screen's own mapping from a lazy-item index (headers and sections included) to a slug, so headers return `null`; it is read through `rememberUpdatedState`, so a new list doesn't restart the effect. It emits once on first composition (a tab or screen coming back into view re-reports its window, which is also how switching the setting on in Settings and returning resolves the window) and again on every settled scroll or list change. 400 ms is a settled-scroll debounce: a fling reports only where it stops. The hook does no I/O and knows no feature: it is a `common/ui` helper like `ObserveAsEvents`.

**Screens.** Each Screen calls the hook for its list and sends `XIntent.VisibleSlugsChanged(slugs: List<String>)`: Home (the Upcoming and Latest lists), Schedule (the selected day's grid), All Shows (the list, `slugAt` skipping letter headers), Bookmarks (the grid). The ViewModel maps the slugs to the `Show`s it already holds (private loaded domain data, [§5.3](#53-title-overlay-in-the-existing-features-modify)) and pushes them into a private `MutableStateFlow<List<Show>>` (`visibleShows`).

**Use case.** `ResolveVisibleTitlesUseCase(visible: Flow<List<Show>>): Flow<Unit>` in `feature/anilist/domain/usecase/`; each ViewModel does `init { resolveVisibleTitles(visibleShows).launchIn(viewModelScope) }` (the single place the rule lives, tested once):

1. `combine(visible, settings.englishTitles.distinctUntilChanged())`; **off emits nothing and cancels any running pass**; **turning it on re-runs the last window** (so the window resolves at once).
2. `collectLatest { shows -> resolve(shows) }`: a new window cancels the previous pass between batches.
3. `resolve`: drop shows with a **matched** row, with a "no match" row whose `retry_after` is in the future, or that failed recently (an in-memory `failedUntil` per slug, `LIST_FAILURE_COOLDOWN = 60 s`, so a rate-limited or offline list isn't retried on every scroll); keep the window's order (visible items first, then the lookahead); take at most `MAX_PER_PASS = 25`; split into batches of `BATCH_SIZE = 10`.
4. For each batch, one `searchCandidatesBatch(titles)` (a `LOW` priority limiter call). Each slug's hints and scoring are the Details ones (`ParseTitleHintsUseCase`, `ScoreMatchCandidatesUseCase`, the same accept rule). Matched slugs get a row with the three titles and `mal_id`; the rest a "no match" row with `retry_after = now + 7 days` (`NO_MATCH_TTL`). The batch's rows are saved in one `upsertMatches` transaction under `NonCancellable`; already saved batches survive a cancelled pass.
5. A failed batch (`RateLimited`, network, parse) is silent: no UI, `failedUntil` set for its slugs, the pass ends. A shared `inFlight` set stops two ViewModels (two tabs) asking for the same slug.

The titles appear through the overlay flow as each batch lands. Cover images are **not** fetched (SubsPlease already has them), and the batch fetches no description, score, staff or characters.

## 5. Architecture

Root: `app/src/main/java/com/zc/bakamitai/`. **new** / **modify**.

### 5.1 `common/` (shared by 2+ features)

| Path | | Responsibility |
|---|---|---|
| `common/domain/model/AppSettings.kt` | modify | `+ englishTitles: Boolean = false` |
| `common/data/local/SettingsLocalDataSource.kt` | modify | key `english_titles`; read in `toAppSettings()`; `setEnglishTitles(enabled)` |
| `common/domain/repository/SettingsRepository.kt`, `common/data/repository/SettingsRepositoryImpl.kt` | modify | `setEnglishTitles(enabled): Result<Unit>` (through `safeDataStoreCall`) |
| `common/domain/model/TitleOverrides.kt` | **new** | `data class TitleOverrides(val isEnabled: Boolean = false, val titles: Map<ShowSlug, String> = emptyMap())` with `titleFor(slug, fallback): String` and `apply(show: Show): Show` |
| `common/domain/repository/ShowTitleRepository.kt` | **new** | `fun observeEnglishTitles(): Flow<Map<ShowSlug, String>>`, `suspend fun getEnglishTitles(): Map<ShowSlug, String>`; implemented by `feature/anilist` |
| `common/domain/usecase/ObserveTitleOverridesUseCase.kt` | **new** | `operator fun invoke(): Flow<TitleOverrides>` (settings `.englishTitles` x titles, `distinctUntilChanged`) |
| `common/domain/usecase/GetTitleOverridesUseCase.kt` | **new** | `suspend operator fun invoke(): TitleOverrides`, the one-shot read for notifications |
| `common/di/CommonModule.kt` | modify | `@Single fun timeSource(): TimeSource = TimeSource.Monotonic` for the limiter |
| `common/ui/util/ReportVisibleSlugs.kt` | **new** | the scroll hook of [§4.8](#48-list-title-resolution): list and grid overloads, `VISIBLE_LOOKAHEAD = 10`, 400 ms debounce, `snapshotFlow`; `@AdaptivePreviews` not needed (non-visual). Unit-tested through a Compose test rule (`ui-test-junit4` is in the catalog) or as a pure `visibleWindow(first, last, total, lookahead)` function tested in `app/src/test` |

### 5.2 `feature/anilist/` (new; data and domain only, no screen)

**data**

| Path | | Responsibility |
|---|---|---|
| `data/remote/AniListService.kt` | new | `@Single`; `search(query, perPage)`, `searchBatch(queries: List<String>, perPage)` (one request, `r0`..`rN` aliases, returns one candidate list per query), `media(id, characterPage, characterPerPage, staffPerPage)`, `castPage(id, page, perPage)`. POSTs `ANILIST_URL` through `AniListRateLimiter.run`, returns DTOs; maps an `errors` body to `DomainError.InvalidData` and a 404 body to `NotFound` |
| `data/remote/AniListQueries.kt` | new | the GraphQL strings: `const val`s for search, details and cast page, and `fun batchSearch(count: Int): String` that builds the aliased query for `count` titles ([anilist-api.md §3](anilist-api.md#3-queries)) |
| `data/remote/AniListRateLimiter.kt` | new | [§4.4](#44-rate-limiter), with `HIGH` / `LOW` priority |
| `data/dto/` (one per file) | new | `GraphQlRequestDTO`, `GraphQlResponseDTO<T>` (`data`, `errors`), `GraphQlErrorDTO`, `SearchDataDTO` (`Page`), `SearchPageDTO`, `SearchMediaDTO` (now with `idMal`), `BatchSearchDataDTO` (the `r0`..`rN` aliases as a `Map<String, SearchPageDTO?>`, decoded by key), `MediaDataDTO` (`Media`), `MediaDTO`, `MediaTitleDTO`, `FuzzyDateDTO`, `StudioConnectionDTO`, `StudioDTO`, `NextAiringEpisodeDTO`, `StaffConnectionDTO`, `StaffEdgeDTO`, `PersonDTO` (id, name, image), `PersonNameDTO`, `PersonImageDTO`, `CharacterConnectionDTO`, `CharacterEdgeDTO` (role, node, `japanese`, `english`), `CharacterDTO`, `PageInfoDTO`, `CastDataDTO`, `CastMediaDTO`. Every field except ids nullable |
| `data/local/AniListDatabase.kt`, `AniListDao.kt`, `AniListMatchEntity.kt` (the title mapping table), `AniListMediaEntity.kt`, `AniListCastPageEntity.kt`, `AniListTitleRow.kt` | new | [§4.3](#43-local-data) |
| `data/mapper/MediaDTOMapper.kt` | new | `MediaDTO.toDomain(fetchedAt, firstCastPage)`; unknown enum -> null; `FuzzyDateDTO` -> `PartialDate`; `airingAt` seconds -> `Instant`; studios names; staff with role |
| `data/mapper/CharacterConnectionDTOMapper.kt` | new | `CharacterConnectionDTO.toDomain(): CastPage` (de-duplicates by character id, first voice actor per language) |
| `data/mapper/SearchMediaDTOMapper.kt` | new | `SearchMediaDTO.toDomain(): MatchCandidate` (now with `malId`); `BatchSearchDataDTO.toDomain(count): List<List<MatchCandidate>>` |
| `data/mapper/MediaDTOEntityMapper.kt` | new | `MediaDTO.toEntity(json, fetchedAt)`: the one DTO -> Entity direction (the repository holds the DTO; domain models can't be serialized) |
| `data/mapper/AniListMediaEntityMapper.kt` | new | `AniListMediaEntity.toDomain(json, castPage)` (decode failure -> `null`) |
| `data/mapper/AniListMatchEntityMapper.kt`, `AniListMatchDomainMapper.kt` | new | match row <-> `AniListMatch` |
| `data/repository/AniListRepositoryImpl.kt` | new | `@Single`, implements `AniListRepository`. Service calls in `safeApiCall`, DAO calls in a private wrapper (`SQLiteException` -> `DomainError.Unknown`) |
| `data/repository/ShowTitleRepositoryImpl.kt` | new | `@Single`, implements the `common` `ShowTitleRepository` from `observeTitleRows()` (non-blank English only) |

**domain**

| Path | | Responsibility |
|---|---|---|
| `domain/model/AniListId.kt` | new | `@JvmInline value class AniListId(val value: Int)` |
| `domain/model/AniListMedia.kt` | new | `id, titles: AniListTitles, synopsis: String?, format: MediaFormat?, status: MediaStatus?, episodes: Int?, season: MediaSeason?, seasonYear: Int?, startDate: PartialDate?, endDate: PartialDate?, averageScore: Int?, genres: List<String>, studios: List<String>, nextAiring: NextAiringEpisode?, staff: List<StaffMember>, firstCastPage: CastPage, siteUrl: String?, fetchedAt: Instant` |
| `domain/model/AniListTitles.kt`, `PartialDate.kt`, `NextAiringEpisode.kt`, `MediaFormat.kt`, `MediaStatus.kt`, `MediaSeason.kt` | new | value types and enums, one per file |
| `domain/model/CastCharacter.kt`, `VoiceActor.kt`, `VoiceActorLanguage.kt`, `CharacterRole.kt`, `StaffMember.kt`, `CastPage.kt` | new | `CastCharacter(id, name, nativeName, imageUrl, role, japaneseVoiceActor: VoiceActor?, englishVoiceActor: VoiceActor?)`, `VoiceActor(id, name, imageUrl)`, `CastPage(characters, page, hasNextPage)` |
| `domain/model/AniListEntry.kt` | new | sealed: `Unknown`, `NoMatch(checkedAt)`, `Pending(id)`, `Matched(media)` |
| `domain/model/AniListMatch.kt`, `MatchCandidate.kt`, `TitleHints.kt` | new | the match row (`slug`, `id?`, `malId?`, `titles`, `score?`, `resolvedAt`, `retryAfter?`), a search result (id, malId, titles, synonyms, format, status, season, seasonYear, startYear), the parsed hints |
| `domain/model/AniListCachePolicy.kt` | new | the TTLs and `needsRefresh(entry, now, force): Boolean` ([§4.5](#45-caching-and-refresh)) |
| `domain/repository/AniListRepository.kt` | new | `observeEntry(slug): Flow<AniListEntry>`, `suspend getEntry(slug): Result<AniListEntry>`, `searchCandidates(query): Result<List<MatchCandidate>>`, `searchCandidatesBatch(queries: List<String>): Result<List<List<MatchCandidate>>>` (`LOW` priority), `getMatches(slugs): Result<Map<ShowSlug, AniListMatch>>`, `saveMatch(slug, candidate, score)` (id, mal id and titles), `saveMatches(results)` (one transaction), `saveNoMatch(slug)`, `refreshMedia(slug, id): Result<Unit>` (fetch + cache), `getCastPage(slug, page): Result<CastPage>` (cache first) |
| `domain/usecase/ParseTitleHintsUseCase.kt`, `ScoreMatchCandidatesUseCase.kt` | new | pure ([§4.2](#42-matching-a-show-to-anilist)) |
| `domain/usecase/ResolveAniListMatchUseCase.kt` | new | hints -> search -> score -> decision -> save; returns `Result<AniListId?>` |
| `domain/usecase/RefreshAniListMediaUseCase.kt` | new | `suspend (slug, title, forceRefresh = false): Result<Unit>`: policy check, resolve if needed, `refreshMedia`; **the only path to the details query** |
| `domain/usecase/ObserveAniListEntryUseCase.kt` | new | `(slug): Flow<AniListEntry>`, cache only |
| `domain/usecase/ResolveVisibleTitlesUseCase.kt` | new | [§4.8](#48-list-title-resolution): `(visible: Flow<List<Show>>): Flow<Unit>`; **the only path to the batched search**; reuses the hints and scorer; `MAX_PER_PASS`, `BATCH_SIZE`, `LIST_FAILURE_COOLDOWN` as named constants |
| `domain/usecase/GetCastPageUseCase.kt` | new | `suspend (slug, page): Result<CastPage>`; **the only path to the characters query** |

**di:** `di/AniListModule.kt` (new): `@Module @ComponentScan("com.zc.bakamitai.feature.anilist")`, providers `aniListDatabase(context)` (`Room.databaseBuilder<AniListDatabase>(context, ANILIST_DATABASE_NAME).build()`) and `aniListDao(database)`. `app/di/AppModule.kt` (modify) adds `AniListModule::class`. The shared `HttpClient` is reused (no second client, one app-wide client per `tech-stack` §6); the Koin `verify()` test needs nothing new.

### 5.3 Title overlay in the existing features (modify)

Each ViewModel injects `ObserveTitleOverridesUseCase` and **keeps the last loaded domain data privately** so it can re-map when the overrides change (the UI models hold already-formatted `UiText`, so they can't be re-titled). The pattern, per screen: `val state = combine(_state, loadedDomain, observeTitleOverrides()) { … }.stateIn(…WhileSubscribed(5_000)…)`, mappers take the `TitleOverrides` (`show.toUIModel(titles)`), never a Composable.

| ViewModel | Change |
|---|---|
| `feature/home/presentation/HomeViewModel.kt` + `HomeState` mappers (`releaserow`, `upcomingcard`), `HomeScreen`, `HomeIntent` | keep `TodayBroadcasts`; map titles through `overrides`; the hook and `VisibleSlugsChanged` |
| `feature/schedule/presentation/ScheduleViewModel.kt` + `ScheduleCardUIModelMapper` | same, for the week's shows |
| `feature/shows/presentation/AllShowsViewModel.kt` + `ShowRowUIModelMapper`, `feature/shows/domain/usecase/FilterShowIndexUseCase.kt` | rows show the override; sorting, grouping and the row key stay on the SubsPlease title; the filter matches the displayed **or** the SubsPlease title |
| `feature/bookmarks/presentation/BookmarksViewModel.kt` + `BookmarkCardUIModelMapper`; `feature/bookmarks/domain/usecase/ObserveBookmarksUseCase.kt` | cards show the override; the *Title A-Z* sort compares **displayed** titles (the use case takes `ObserveTitleOverridesUseCase`) |
| `feature/bookmarks` notification path (the use case that hands `EpisodeAlert`s to `ReleaseAlertNotifier`, `ApplyReleaseCheckUseCase`: read it first) | `GetTitleOverridesUseCase` once per run; `alert.copy(show = overrides.apply(alert.show))`; `ReleaseAlertNotifierImpl` and the UI mapper stay untouched |
| `feature/details/presentation/DetailsViewModel.kt` | top bar, hero title and share text use the override ([§5.5](#55-mvi-contract)) |

**The scroll hook, per list screen** ([§4.8](#48-list-title-resolution)). Each of the four ViewModels also gets an intent `VisibleSlugsChanged(slugs: List<String>)`, a private `visibleShows: MutableStateFlow<List<Show>>` (the slugs looked up in the loaded domain data), and `init { resolveVisibleTitles(visibleShows).launchIn(viewModelScope) }`. Each Screen calls `ReportVisibleSlugs(listState, slugAt, onSlugs = { onIntent(XIntent.VisibleSlugsChanged(it)) })`:

| Screen | List state | `slugAt(index)` |
|---|---|---|
| `HomeScreen` | its `LazyListState` | the Upcoming / Latest row at that lazy index (section headers -> `null`) |
| `ScheduleScreen` | the selected day's `LazyGridState` | the day's card at the index (the day header item -> `null`); a tab change is a new list and re-reports |
| `AllShowsScreen` | its `LazyListState` | the row at the index (letter headers -> `null`); a search filter changes the list and re-reports the (new) window |
| `BookmarksScreen` | its `LazyGridState` | the card at the index (header and chips -> `null`) |

Details and Cast don't use it. Existing Screen previews and ViewModel tests need the new intent only where they construct state.

The bookmark's stored title (`bookmark.title`) is never rewritten.

### 5.4 `feature/details/` (modify) and `feature/details/cast/` (new sub-feature)

**Details, presentation** (the parent keeps `ShowOverview`, the repository and `GetShow*` use cases unchanged):

| Path | | Responsibility |
|---|---|---|
| `presentation/DetailsState.kt`, `DetailsIntent.kt`, `DetailsEffect.kt`, `DetailsViewModel.kt` | modify | [§5.5](#55-mvi-contract) |
| `presentation/DetailsScreen.kt` | modify | hero, sticky `DetailsTabsView`, `when (state.selectedTab)` -> `infoTabItems(...)`, `castTabItems(...)`, `episodesTabItems(...)` (private `LazyListScope` functions; if Detekt's `TooManyFunctions` trips, move them to `presentation/component/` views). Scroll-to-tab-row on tab change |
| `presentation/DetailsRoute.kt` | modify | `onOpenCast: () -> Unit`; effect `OpenCast` -> callback; `OpenAniList(url)` -> `context.openLink` |
| `presentation/navigation/DetailsNavigation.kt` | modify | `detailsEntry(onNavigateBack, onOpenCast: (String) -> Unit)` |
| `presentation/model/DetailsTab.kt` | new | `enum class DetailsTab { INFO, CAST, EPISODES }` |
| `presentation/model/AniListUIState.kt` | new | sealed: `Loading`, `NoMatch`, `Error(error: ErrorUIModel)`, `Content(info: MediaInfoUIModel, cast: CastPreviewUIModel)` |
| `presentation/model/MediaInfoUIModel.kt`, `CastPreviewUIModel.kt`, `NextEpisodeUIModel.kt` | new | display-ready: all `UiText`, `ImmutableList`s, `siteUrl: String?` |
| `presentation/mapper/MediaInfoUIModelMapper.kt`, `CastPreviewUIModelMapper.kt`, `AniListSynopsisMapper.kt` | new | domain -> UI. Synopsis: `<br>` to newline, `<i>` / `<b>` stripped, other tags stripped, entities decoded, trailing blank lines trimmed (plain text, like the current card; Q10). Labels: `MediaFormat` / `MediaStatus` / `MediaSeason.toLabel(): UiText`; score `"78%"`; next episode day through the shared day-name mapper and `UiText.TimeValue` |
| `presentation/component/detailstabs/DetailsTabsView.kt` | new | the tab row |
| `…/component/titlescard/TitlesCardView.kt` (+ skeleton) | new | [§2.2](#22-info-tab-new) item 1 |
| `…/component/mediainfocard/MediaInfoCardView.kt` (+ skeleton) | new | key facts rows; its own `model/` if only it renders them |
| `…/component/nextepisoderow/NextEpisodeRowView.kt` | new | next episode |
| `…/component/genrepills/GenrePillsView.kt` | new | pills |
| `…/component/anilistattribution/AniListAttributionView.kt` | new | credit + open link |
| `…/component/castsectionheader/CastSectionHeaderView.kt` | new | title + optional See all |
| `…/component/characterrow/CharacterRowView.kt` (+ `CharacterRowSkeletonView`), `component/voiceactorline/VoiceActorLineView.kt`, `model/CharacterUIModel.kt`, `model/VoiceActorUIModel.kt`, `mapper/CharacterUIModelMapper.kt` | new | the row also used by the Cast screen (a sub-feature may import its parent) |
| `…/component/staffrow/StaffRowView.kt` (+ skeleton), `model/StaffUIModel.kt`, `mapper/StaffUIModelMapper.kt` | new | staff row |
| `…/component/personavatar/PersonAvatarView.kt` | new | 56 dp circular Coil avatar with the person-icon placeholder; used by the character and staff rows, so it sits one level up |
| `…/component/synopsiscard/SynopsisCardView.kt` | modify | none to the view; the screen passes AniList's synopsis `UiText` when available |

**Cast sub-feature** `feature/details/cast/presentation/` (no `data`, no `domain`: it uses `anilist.domain`; no `di`: Details' `@ComponentScan` registers it):

| Path | | Responsibility |
|---|---|---|
| `CastState.kt`, `CastIntent.kt`, `CastEffect.kt`, `CastViewModel.kt`, `CastRoute.kt`, `CastScreen.kt` | new | [§5.5](#55-mvi-contract) |
| `model/CastRowUIModel` use | | reuses `CharacterUIModel` from the parent |
| `navigation/CastNavKey.kt` | new | `@Serializable data class CastNavKey(val slug: String) : NavKey` (id only) |
| `navigation/CastNavigation.kt` | new | `Navigator.navigateToCast(slug)`, `EntryProviderScope<NavKey>.castEntry(onNavigateBack)` |

**app/navigation:** `AppEntryProvider.kt` (modify) `appEntryProvider`: `detailsEntry(onNavigateBack = navigator::goBack, onOpenCast = navigator::navigateToCast)` and `castEntry(onNavigateBack = navigator::goBack)`. Add `CastNavKey` to `NavKeySerializationTest`. Details does not import the sub-feature.

**Settings (modify), `feature/settings/`:**

| Path | | Responsibility |
|---|---|---|
| `domain/usecase/UpdateEnglishTitlesUseCase.kt` | new | `suspend operator fun invoke(enabled): Result<Unit>` |
| `presentation/SettingsState.kt`, `SettingsIntent.kt`, `SettingsViewModel.kt` | modify | `englishTitles: SwitchPreferenceUIState?`; `EnglishTitlesToggled(enabled)`; reduced from `settings.englishTitles` |
| `presentation/component/switchpreference/SwitchPreferenceView.kt` (+ skeleton), `model/SwitchPreferenceUIState.kt`, `mapper/SwitchPreferenceUIModelMapper.kt` | new | the generic switch row (`AlertsPreferenceView` stays as is; Q11) |
| `presentation/SettingsScreen.kt` | modify | the row at the bottom of the Appearance card |

**Backup (modify), `feature/settings/backup/`:** `data/dto/BackupSettingsDTO.kt` (+ `englishTitles`), `data/mapper/BackupDTOMapper.kt`, `data/mapper/BackupDomainMapper.kt`, `domain/usecase/RestoreBackupUseCase.kt` (writes the sixth setting; `Backup.settings` is `AppSettings`, so the model needs no change).

**Resources** (`app/src/main/res/values/strings.xml`, referenced as `StringResource.x`): `details_tab_info`, `details_tab_cast`, `details_tab_episodes`, `anilist_title_romaji`, `anilist_title_english`, `anilist_title_native`, `anilist_fact_score`, `_format`, `_status`, `_episodes`, `_season`, `_studios`, `anilist_next_episode`, `anilist_season_label` (`%1$s %2$d`), `anilist_synopsis_empty`, format / status / season / role label strings, `anilist_no_match_title`, `anilist_no_match_description`, `anilist_attribution`, `anilist_open`, `cast_section_characters`, `cast_section_staff`, `cast_see_all`, `cast_title`, `cast_empty`, `cast_load_more_error`, `cast_voice_japanese`, `cast_voice_english`, `cd_cast_row` (merged description with `%1$s %2$s %3$s %4$s`), `settings_english_titles_title`, `settings_english_titles_description`, `cd_tabs`. Tab and English-titles strings are new; error strings reuse `error_*`.

### 5.5 MVI contract

**DetailsState** (additions; all other fields as today)

```kotlin
val selectedTab: DetailsTab = DetailsTab.INFO
val aniList: AniListUIState = AniListUIState.Loading
```
`DetailsIntent` additions: `TabSelected(tab: DetailsTab)`, `RetryAniList`, `SeeAllCastClicked`, `OpenAniListClicked`. `DetailsEffect` additions: `OpenCast(slug: String)`, `OpenAniList(url: String)` (a failed AniList refresh over a cache reuses `ShowError`).

`DetailsViewModel` (modify): inject `ObserveAniListEntryUseCase`, `RefreshAniListMediaUseCase`, `ObserveTitleOverridesUseCase`. After the overview loads, `aniListJob = launch { refreshAniList(title, forceRefresh) }`, independent of the episodes job. A private `_aniListStatus` (`isRefreshing`, `error: ErrorUIModel?`) feeds the reducer:

```kotlin
val state = combine(_state, observeIsBookmarked(slug), observeAniListEntry(slug), observeTitleOverrides(), _aniListStatus) { … }
```
Reduction: `Matched` -> `Content` (cache wins over a refresh error, which is also sent once as `ShowError`); `NoMatch` -> `NoMatch`; `Unknown` / `Pending` -> `Error` when the status holds an error, else `Loading`. The title (header, share text) is `overrides.titleFor(slug, overview.show.title)`. `Refresh` also calls `RefreshAniList(force = true)`, not awaited by `isRefreshing`.

**CastState / CastIntent / CastEffect**

```kotlin
@Immutable data class CastState(
    val title: UiText? = null,                              // the show's displayed title
    val characters: ImmutableList<CharacterUIModel> = persistentListOf(),
    val isLoading: Boolean = true,                          // page 1, nothing to show
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val error: ErrorUIModel? = null,                        // page 1 failed, nothing to show
    val hasLoadMoreError: Boolean = false,
)
sealed interface CastIntent { Load; Retry; LoadMore; RetryLoadMore; BackClicked }
sealed interface CastEffect { NavigateBack }
```
`CastViewModel(@InjectedParam slug: String, getCastPage: GetCastPageUseCase, observeAniListEntry, observeTitleOverrides)`; `init { onIntent(Load) }`; `LoadMore` is ignored while loading, with no next page, or after an error until `RetryLoadMore`; a page's characters are appended de-duplicated by id; `title` follows `observeAniListEntry` + overrides through `combine(...)`.

Allowed-calls rule: `RefreshAniListMediaUseCase` only from `DetailsViewModel`, `GetCastPageUseCase` only from `CastViewModel`.

## 6. Dependencies

- **Libraries: none new.** Ktor (shared client), kotlinx.serialization, Room (`bakamitai.android.room` already applied to `:app`), Coil, Material 3, kotlinx-datetime and kotlinx-collections-immutable are all in the catalog and `tech-stack` §1; `kotlin.time.TimeSource` is stdlib. Compose RichText is **not** needed (the synopsis is plain text, Q10).
- **Skill updates first:** `structure` (a feature with no screen may omit `presentation/`; add `anilist` and `details/cast` to the current-state notes and the placement lookup) and, optionally, `tech-stack` §6 (second Room database `anilist.db`, AniList over the shared `HttpClient`). The planner does not edit skills: step 1.
- **Earlier plans / code reused:** Details ([4-details.md](4-details.md)), Bookmarks (Room pattern, [5-bookmarks.md §4.3](5-bookmarks.md#43-local-data)), Settings and Backup ([6](6-settings.md), [7](7-backup.md)), `SafeApiCall`, `ErrorView`, `EmptyStateView`, skeletons, `Context.openLink`, `UiText.TimeValue`, the day-name mapper.
- **Unblocks:** a later manual re-match, a full staff screen, and AniList data for Schedule cards, all without schema work (the cache already has the data).

## 7. Testing

All new code is covered; `Fake…` classes are hand-written next to the tests (`best-practices` §6).

**Fixtures** (`app/src/test/resources/anilist/`, **hand-written from the docs, not captured**; replace with trimmed real responses in step 1 and add the quirks the real API shows): `search_re_zero.json` (season 1, 2 and 3, a movie, an OVA), `search_batch_10.json` (aliases with candidates, with none, and `null`), `search_empty.json`, `media_airing.json` (`nextAiringEpisode` set, English title null), `media_finished.json`, `media_partial_dates.json`, `media_nulls.json`, `media_unknown_enums.json`, `cast_page_1.json` (`hasNextPage: true`, a character with no English actor, a duplicate character), `cast_page_2_last.json`, `error_not_found_404.json`, `error_validation_400.json`, `errors_with_200.json`.

**Unit tests** (mirroring packages under `app/src/test/java/com/zc/bakamitai/`):

| Class | Covers |
|---|---|
| `feature/anilist/data/remote/AniListServiceTest` (`MockEngine`) | the batched query (10 aliases, one variable each, response keys `r0`..`r9`, a null alias), POST to the one URL, JSON body (`query`, `variables`), DTO decoding of each fixture, null / partial fields, unknown enum, `errors` body -> `InvalidData`, 404 -> `NotFound`, 400 -> `Unknown` |
| `…/AniListRateLimiterTest` (`TestTimeSource`, virtual time) | `HIGH` goes before a waiting `LOW`, `LOW` fails fast while blocked, serialized order, burst of 2 then one per 2 s, `Retry-After` <= 5 s waits and retries once, a long one throws `RateLimited` and blocks later calls without a request, back-off doubles then resets, `Remaining: 0`, cancellation frees the mutex |
| `…/mapper/MediaDTOMapperTest`, `CharacterConnectionDTOMapperTest`, `SearchMediaDTOMapperTest`, `AniListMediaEntityMapperTest` | every quirk of [anilist-api.md §4](anilist-api.md#4-response-shapes-and-quirks-unverified), a corrupt payload -> `null` |
| `…/repository/AniListRepositoryImplTest` (in-memory fake `AniListDao`, `MockEngine`) | `Unknown` / `NoMatch` / `Pending` / `Matched` entries, save order and the NonCancellable write, page 1 written with the details, other pages dropped on refresh, cast page cache hit and miss, `SQLiteException` -> `Unknown`, `429` -> `RateLimited` |
| `…/repository/ShowTitleRepositoryImplTest` | English titles only, blanks dropped, DB error -> empty |
| `feature/anilist/domain/usecase/ParseTitleHintsUseCaseTest` | the table in [§4.2](#42-matching-a-show-to-anilist) (`Re:Zero ... S3`, `... 2nd Season`, `(2019)`, `Part 2`, `Movie`, Roman numerals, curly apostrophes) |
| `…/ScoreMatchCandidatesUseCaseTest`, `ResolveAniListMatchUseCaseTest` | Re:Zero S3 picks season 3 not 2; no hint avoids "Season 3"; year hint; movie vs TV; ordinal fallback; below threshold and ambiguous -> `NoMatch` saved; fallback search at most once |
| `…/RefreshAniListMediaUseCaseTest`, `domain/model/AniListCachePolicyTest` | every row of the [§4.5](#45-caching-and-refresh) table, finished vs airing, 1-minute cooldown, stale served on failure, `Pending` skips the search, no request when fresh |
| `…/ObserveAniListEntryUseCaseTest`, `GetCastPageUseCaseTest` | pass-through, page 1 from cache |
| `…/ResolveVisibleTitlesUseCaseTest` (fake repository, `TestScope`, fake settings flow) | toggle off: no repository call, a running pass is cancelled; toggle on re-runs the last window; resolved and not-yet-retryable "no match" slugs skipped; unresolved ones batched 10 per request in window order, at most 25 per pass; matched rows saved with titles and `mal_id`, misses saved with `retry_after`; an expired `retry_after` is retried; a failed batch saves nothing, sets the 60 s cooldown and is silent; a new window cancels the old pass between batches but keeps saved batches; two collectors don't request the same slug twice |
| `common/ui/util/VisibleWindowTest` (pure function) and a Compose test of `ReportVisibleSlugs` (`createComposeRule`, instrumented) | the window = visible + lookahead, clamped to the item count, headers skipped, debounced to the settled scroll, one report on first composition, none while the list is unchanged |
| `common/domain/usecase/ObserveTitleOverridesUseCaseTest`, `GetTitleOverridesUseCaseTest`, `TitleOverridesTest` | switch off -> empty, on -> English only, a null English keeps the fallback, a cache change re-emits, equal maps don't |
| `feature/details/presentation/mapper/*MapperTest` | synopsis cleanup (`<br>`, `<i>`, entities, "(Source: ...)"), labels, score "78%", partial season, next episode in the past hidden, time as `TimeValue`, empty lists |
| `feature/details/presentation/DetailsViewModelTest` (extend) | tab selection, `Loading` -> `Content`, `NoMatch`, `Error` without cache, stale `Content` + one `ShowError`, title override applied and reactive, See all effect, Retry, pull-to-refresh forces AniList and doesn't wait for it |
| `feature/details/cast/presentation/CastViewModelTest` | first page, `LoadMore` appends and de-duplicates, ignored while loading and after the last page, load-more error + `RetryLoadMore`, page-1 error + `Retry`, empty |
| `feature/settings/presentation/SettingsViewModelTest`, `domain/usecase/UpdateEnglishTitlesUseCaseTest`, `common/data/local/SettingsLocalDataSourceTest` | the switch reduces from and saves to the store; default false |
| `Home/Schedule/AllShows/Bookmarks ViewModelTest` (extend: `VisibleSlugsChanged` reaches the use case with the loaded `Show`s), `FilterShowIndexUseCaseTest`, `ObserveBookmarksUseCaseTest` | titles switch when the setting or the cache changes; unmatched shows keep their title; All Shows keeps its order and matches both titles; *Title A-Z* sorts by displayed title; notification path replaces the title |
| `feature/settings/backup/data/mapper/BackupDTOMapperTest`, `domain/usecase/CreateBackupUseCaseTest`, `RestoreBackupUseCaseTest` | `english_titles` round trip; an old file without it restores `false`; unknown value ignored; the cache is never read or written |
| `NavKeySerializationTest` (add `CastNavKey`), `NavigatorTest`, `KoinModulesTest` | key round trip; `CastNavKey` is pushed on the app back stack; Koin graph resolves |
| `AllowedAniListCallersTest` (new, reads the sources) | only `DetailsViewModel` (`RefreshAniListMediaUseCase`), `CastViewModel` (`GetCastPageUseCase`) and the four list ViewModels (`ResolveVisibleTitlesUseCase`) import the three network use cases; no worker, notifier, backup class or other ViewModel imports them, `AniListRepository` or `AniListService` |

**Instrumented** (`app/src/androidTest/java/com/zc/bakamitai/feature/anilist/data/local/AniListDaoTest`, `Room.inMemoryDatabaseBuilder`): upsert / observe match, `upsertMatches` in one transaction, `getMatches` for a window, `saveMedia` transaction (page 1 written, other pages deleted, the match row's titles updated), `observeTitleRows` (only rows with an English title; re-emits on change).

**Previews** (`@AdaptivePreviews`, light x dark x compact x expanded): `InfoTabContent`-level previews through `DetailsScreen` states (Info content, Info loading, no match, error; Cast content, loading, empty; Episodes as before), `CastScreen` (content, loading, loading more, load-more error, error, empty), each new view and its skeleton (`TitlesCardView`, `MediaInfoCardView`, `NextEpisodeRowView`, `GenrePillsView`, `AniListAttributionView`, `CastSectionHeaderView`, `CharacterRowView` with both actors / one / none, `StaffRowView`, `PersonAvatarView`, `DetailsTabsView`, `SwitchPreferenceView` on / off / loading), and the Settings states with the new row.

## 8. Implementation steps

Each step builds and passes the existing tests. **Done when** is the check.

1. [ ] **Verify the API and update the skills (blockers).** From a networked machine, run the three queries in [anilist-api.md §3](anilist-api.md#3-queries) with `curl`; record real responses, the real rate-limit headers, the complexity result for `characterPerPage: 25`, and the `description` format; correct `anilist-api.md` and the fixtures in this plan. Update the `structure` skill (feature without `presentation`; list `anilist`, `details/cast`). **Done when:** `anilist-api.md` has no **(unverified)** left that the code depends on (or each is listed in Q-notes), and the `structure` skill allows the new feature.
2. [ ] **Docs:** update `context.md` (§1, §3.5, §3.6, §5, §6), `api.md` §7 (one line pointing to AniList and the no-polling rule), and `CLAUDE.md`'s "Current state" **at the end** (step 21). **Done when:** the spec and the plan agree.
3. [ ] **Common, settings:** `AppSettings.englishTitles`, `SettingsLocalDataSource` key `english_titles` and setter, `SettingsRepository` + impl `setEnglishTitles`, `FakeSettingsRepository`. **Done when:** `SettingsLocalDataSourceTest` and `SettingsRepositoryImplTest` pass for default, write and read.
4. [ ] **Common, title overlay:** `TitleOverrides`, `ShowTitleRepository`, `ObserveTitleOverridesUseCase`, `GetTitleOverridesUseCase`, a `FakeShowTitleRepository`, `TimeSource` provider. **Done when:** their unit tests pass.
5. [ ] **AniList domain:** models, `AniListEntry`, `AniListCachePolicy`, `AniListRepository`, `ParseTitleHintsUseCase`, `ScoreMatchCandidatesUseCase`, `ResolveAniListMatchUseCase`, `RefreshAniListMediaUseCase`, `ObserveAniListEntryUseCase`, `GetCastPageUseCase`, `ResolveVisibleTitlesUseCase`, `FakeAniListRepository`. **Done when:** the domain tests of [§7](#7-testing) pass and the architecture `grep` for `domain` prints nothing.
6. [ ] **AniList remote:** DTOs (incl. the batch), `AniListQueries` (incl. `batchSearch(count)`), `AniListRateLimiter` with priorities, `AniListService`, fixtures. **Done when:** `AniListServiceTest` (batch included) and `AniListRateLimiterTest` pass; first confirm in step 1 that a 10-alias query is accepted live (Q16).
7. [ ] **AniList local:** entities, `AniListDao`, `AniListDatabase`, `AniListModule`, `AppModule` include. **Done when:** `assembleDevelopmentDebug` writes `app/schemas/.../AniListDatabase/1.json` (commit it) and `AniListDaoTest` passes on an emulator (the match table carries titles, `mal_id` and `retry_after`).
8. [ ] **AniList data glue:** mappers, `AniListRepositoryImpl`, `ShowTitleRepositoryImpl`. **Done when:** the repository and mapper tests pass and `KoinModulesTest` passes (`AniListRepository` and `ShowTitleRepository` resolve).
9. [ ] **Settings switch:** `UpdateEnglishTitlesUseCase`, `SwitchPreferenceView` (+ skeleton, previews), state / intent / ViewModel / screen changes, strings. **Done when:** the switch persists across restarts in the running app and `SettingsViewModelTest` passes.
10. [ ] **Backup:** DTO, both mappers, `RestoreBackupUseCase`, Auto Backup rules for `anilist.db`. **Done when:** the round-trip, old-file and exclusion tests pass, and `grep -rn anilist` in the backup feature finds only the settings field.
11. [ ] **Titles in Home, Schedule, All Shows:** ViewModels, mappers, `FilterShowIndexUseCase`. **Done when:** with a seeded `anilist.db` (or fakes) and the switch on, the three screens show English titles, and switching the setting updates open tabs; tests pass.
12a. [ ] **Scroll hook:** `common/ui/util/ReportVisibleSlugs.kt` (list and grid overloads, pure `visibleWindow`), with its tests. **Done when:** `VisibleWindowTest` passes and a throwaway Compose test shows one report per settled scroll.
12b. [ ] **List resolution wiring:** `VisibleSlugsChanged`, `visibleShows` and `resolveVisibleTitles(...)` in the four list ViewModels, the hook in the four Screens ([§5.3](#53-title-overlay-in-the-existing-features-modify)). **Done when:** with the switch on, scrolling Home, Schedule, All Shows and Bookmarks sends one batched request per 10 unresolved shows (check the debug log), titles pop in as batches land, scrolling back sends none, the switch off sends none, switching it on resolves the visible window, and the four ViewModel tests pass.
12. [ ] **Titles in Bookmarks and notifications:** `BookmarksViewModel`, `ObserveBookmarksUseCase` sort, the alert path. **Done when:** *Title A-Z* orders by displayed title and a new alert's notification carries the English title; tests pass.
13. [ ] **Details view model and state:** `DetailsTab`, `AniListUIState`, UI models and mappers, intents, effects, the `combine`, the refresh job, title override. **Done when:** `DetailsViewModelTest` and the mapper tests pass; no UI yet.
14. [ ] **Details components:** every new view and skeleton from [§5.4](#54-featuredetails-modify-and-featuredetailscast-new-sub-feature), with previews. **Done when:** the Compose reports show them `restartable skippable` with no unstable parameters.
15. [ ] **Details screen:** tab row, the three tabs, scroll-to-tab-row, `DetailsRoute` callbacks. **Done when:** on a device, a first open of a show runs two requests (check the debug log), a second open none, and each tab shows content, skeleton, no-match and error states (fake the network off).
16. [ ] **Cast sub-feature:** MVI files, Screen, Route, `CastNavKey`, `castEntry`, `AppEntryProvider` wiring, `NavKeySerializationTest` entry. **Done when:** See all opens the pushed Cast screen, page 1 shows with no request, scrolling loads page 2, and back returns to Details.
17. [ ] **Strings and accessibility pass:** every string through `UiText`, content descriptions, TalkBack merge. **Done when:** the `conventions` §2.5 `grep` prints nothing.
18. [ ] **Allowed-callers test:** `AllowedAniListCallersTest`. **Done when:** it passes and fails if `HomeViewModel` injects `AniListRepository`.
19. [ ] **Previews and Compose reports:** every state of [§7](#7-testing). **Done when:** `./gradlew assembleProductionRelease && grep -rn "unstable" app/build/compose_compiler/*-composables.txt` prints nothing for the new Screens and Views.
20. [ ] **Verification:** `./gradlew detekt` (zero findings), `./gradlew testDevelopmentDebugUnitTest`, `./gradlew connectedDevelopmentDebugAndroidTest`, and the `architecture`, `structure`, `tech-stack` (Room only in `data/local` and `di`) and `library-management` checks. **Done when:** all pass.
21. [ ] **Docs, last:** `CLAUDE.md` "Current state", `structure` skill's current-state paragraph, this plan's "Implementation notes". **Done when:** the docs describe the code.

## 9. Acceptance criteria

- With the network on, opening a never-opened show's Details sends exactly **two** AniList requests (a search and the details), shows the Info tab with titles, score, format, status, episodes, season, studios, genres and synopsis, and a second open of that show within a day sends **none**.
- A show matched to the wrong season is never shown: "Re:Zero kara Hajimeru Isekai Seikatsu S3" (or any title with a season marker) resolves to that season's entry, or to "No AniList info for this show yet".
- **English titles off:** no AniList request is sent from Home, Schedule, All Shows or Bookmarks, however they are scrolled. **On:** scrolling a list resolves only the visible items and the next 10, one request per 10 unresolved shows, never more than 3 per pass, and a show already resolved (or a miss inside its 7 days) is never requested again. Switching it on resolves the visible window at once; titles appear as each batch lands.
- A notification, a backup, a restore, a worker and app start never send an AniList request (verified with the debug network log).
- Opening Details for a show the list pass already matched sends **one** request (details), not two; opening it while a list batch is queued is not delayed behind the batch.
- With airplane mode on, Details shows the cached AniList data (stale) with no error over it; with no cache, the Info and Cast tabs show the Retry error view and the Episodes tab and the hero are unaffected.
- A `429` (simulated) shows the Retry error view or the cache, makes no further AniList request for the blocked period, and recovers on the next Retry after it.
- A show whose airing status is "Releasing" refreshes after a day; a "Finished" show only after a week.
- The tab row shows Info, Cast & Staff and Episodes; the Episodes tab behaves exactly as before; tabs keep their selection across rotation.
- Cast & Staff shows 8 characters with Japanese and English voice actors and 6 staff; **See all** (only when there are more) opens the Cast screen, which shows page 1 instantly and loads 25 more as you scroll, with skeleton rows while loading and a Retry row on failure.
- Settings -> Appearance has an **English titles** switch, off by default. On: Home, Schedule, All Shows, Bookmarks, Details and new notifications show the cached English title where there is one and the SubsPlease title otherwise, including on screens already open; off: everything is as before. Data is fetched whether it is on or off.
- All Shows keeps its alphabetical order and sections with the switch on, and searching finds a show by its English or its SubsPlease title.
- Backup then restore keeps the switch's value; an older backup file restores it to off; the backup file contains no AniList data; `anilist.db` is excluded from Android Auto Backup.
- Every loading state is a skeleton, every error uses `ErrorView`, no spinner anywhere (except the existing pull-to-refresh); light and dark and compact, medium and expanded all lay out correctly; TalkBack reads each cast row as one item.
- `./gradlew detekt`, the unit tests and the instrumented tests pass.

## 10. Open questions

| # | Question | Recommendation |
|---|---|---|
| Q1 | `feature/anilist` has no `presentation`, against `structure` §1 ("MUST create all four"). | Allow it (a feature with no screen may omit `presentation`) and update the skill in step 1. The alternative, hiding AniList inside `feature/details`, makes Home, Schedule, All Shows and Bookmarks depend on Details. |
| Q2 | Can AniList's real complexity limit take `characters(perPage: 25)` with two voice-actor lists in the details query? | Unknown (sandbox); verify in step 1. If refused, lower `CHARACTER_PAGE_SIZE` (details and Cast pages share it) to 10-15; the design doesn't change. |
| Q3 | Default tab: Info (the owner's order) or Episodes (what most users open Details for)? | Info, per the owner's order; remember nothing. Revisit after use. |
| Q4 | English titles in All Shows: re-sort and regroup by the displayed title? | No. Keep order and sections on the SubsPlease title (stable index, only matched shows would move); search matches both. |
| Q5 | Bookmarks *Title A-Z*: sort by the displayed title? | Yes, because the user reads that title. |
| Q6 | A full staff list? | Out of v1; the Cast screen lists characters only. Staff is the 6 shown on the tab. |
| Q7 | A way to correct a wrong or missing match? | Out of v1. Pull-to-refresh retries a "no match"; a wrong accepted match stays until the app data is cleared. A later "Wrong show?" action needs a candidate picker (the data already exists). |
| Q8 | Pull-to-refresh on the Cast screen? | No; the Details refresh refetches page 1. |
| Q9 | A second, fallback search when the first finds nothing acceptable? | Yes, one, with a different query (the title without a " - subtitle" or text in parentheses); the result is cached either way, so a show costs at most 3 requests per week of failure. |
| Q10 | Synopsis as Markdown (Compose RichText) or plain text? | Plain text, like the SubsPlease synopsis card today; no `MarkdownView` exists in the repo yet. |
| Q11 | Refactor the alerts row onto `SwitchPreferenceView`? | Not now (the alerts row has permission states); a follow-up. |
| Q12 | Match hint from the first episode's release date (episode 01's `release_date` vs AniList `startDate`)? | v1.1. It resolves the hardest ambiguities, but Details loads episodes after the overview and the date is skewed by an hour ([api.md §3.5](api.md#35-show-episodes)); v1 uses title hints only. |
| Q13 | Restore of an old backup resets *English titles* to off. | Accept (the same rule as every other setting); a missing key could instead keep the current value, but that differs from the other five. |
| Q14 | AniList terms of use (attribution, no heavy use, caching limits). | Attribution is in the plan; re-read AniList's terms before release (unverified here). |
| Q16 | Does AniList accept a 10-alias batched search (complexity)? Batches of 10 or 25? | Unverified. Start at 10 with `perPage: 5` per alias; verify in step 1 and raise towards 25 only if the live complexity allows. The constant is `BATCH_SIZE`. |
| Q17 | Resolve in lists regardless of the toggle? | No (see the summary): resolve only while it is on, and re-run the visible window when it is switched on. |
| Q18 | Fetch `coverImage` in the light pass? | No: SubsPlease covers exist and the extra bytes cost nothing useful. Add `coverImage { medium }` to the fragment only if a later feature needs it. |
| Q19 | Should the list pass also run for Bookmarks when the toggle is off, because the Bookmarks screen may be used offline? | No; same rule for every list. |
| Q15 | Should "Open on AniList" exist at all? | Yes: it is free (`siteUrl`) and satisfies the credit; drop it if the owner prefers. |

## 11. Implementation notes

### Second pass (2026-11-29, on a networked machine)

Steps 1 to 21 are done except two device checks: no emulator or device was connected, so the instrumented tests (`AniListDaoTest`, the updated `ReleaseCheckWorkerTest`) compile but were not run, and nothing was checked on screen. Gates: `assembleDevelopmentDebug`, `assembleProductionRelease`, `testDevelopmentDebugUnitTest` (781 tests) and `detekt` (zero findings) pass; the Compose report lists every new Screen and View as `restartable skippable` with no unstable parameter.

- **Step 1, verified live** ([anilist-api.md](anilist-api.md)): every query is accepted, 25 characters with both voice-actor lists and 10 aliases included (Q2, Q16: no complexity error). The limit is 30 a minute and **each alias costs a point**, so the token bucket of §4.4 was replaced by a points window (a batch of 10 would have used a third of the minute as "one request"). Trimmed real responses are the `*_live.json` fixtures; `LiveCaptureTest` maps them, and the matcher picks Re:Zero seasons 1, 3 and 4 from the real franchise list.
- The fallback search (Q9) is scored on the fallback title itself; scored on the full title it could never pass.
- `AniListDao` is split into `AniListMatchDao` and `AniListMediaDao` (Detekt's function limit); `saveMedia` still writes the match row in its transaction. The schema is unchanged (version 1, committed).
- **Title overlay:** the list ViewModels keep SubsPlease's titles in their own state and lay the overrides over the UI models last (`withTitles`, one mapper per screen, `common/ui/mapper/TitleUIModelMapper.kt`), instead of re-mapping domain data. All Shows re-filters with the English titles while a query is typed; Bookmarks sorts in `ObserveBookmarksUseCase`; alerts read `GetTitleOverridesUseCase` in `ApplyReleaseCheckUseCase`.
- **Scroll hook:** `ReportVisibleSlugs` takes `slugsAt: (Int) -> List<String>`, so Home's carousel item reports all its shows; a new list lambda re-reports the window.
- **Details:** the Info and Cast & Staff tabs are components (`InfoTabView`, `CastTabView`) that own their sub-components, so the Screen file stays under Detekt's limits; each tab is one lazy item (the Episodes tab keeps its rows lazy). Tabs switch without `AnimatedContent`. Failure, no-match and empty texts never name AniList or SubsPlease (owner's request, 2026-11-29): `toAniListErrorUIModel` maps to "Can't load this show's details…", "Too many requests right now…" or the shared `error_generic`, the no-match state reads "No more details yet", and the empty cast "No characters are listed for this show yet." Only the Info tab's credit ("Data from AniList", "Open on AniList") names AniList, as its terms ask. "Open on AniList" reuses `DetailsEffect.OpenWebLink`. A failed refresh reads the cache itself to choose snackbar or error view.
- **Cast screen:** one `LazyVerticalGrid(GridCells.Adaptive(360.dp))` for every width; the title is AniList's (English while the switch is on, else romaji), since the Cast screen has only the slug.

### First pass (sandbox, no network)

No step is ticked: every **Done when** needs a Gradle run (unit tests, Detekt, build) or a device, and none was possible. Gradle cannot resolve AGP or the kotlin-dsl plugin (Google Maven is blocked by the proxy with 403, there is no Android SDK), and anilist.co and subsplease.org are unreachable.

Written, uncompiled and untested: steps 2 to 10 in code (docs, settings key, title overlay, AniList domain, remote, local, data glue, Settings switch, backup), plus their unit tests.
Not started: steps 11, 12a, 12b, 12 (titles in Home, Schedule, All Shows, Bookmarks, notifications; scroll hook), 13 to 16 (Details tabs, Cast sub-feature), 17 (accessibility pass), 18 (`AllowedAniListCallersTest`), the instrumented `AniListDaoTest`, 19 to 21 (previews and Compose reports, verification, `CLAUDE.md` final pass).

Deviations and decisions:
- Step 1: no live verification was possible. The fixtures under `app/src/test/resources/anilist/` are hand-written, and every query shape, the complexity limits (25 characters, 10 aliases) and the rate-limit headers stay **unverified**. `AniListQueries` says so in its KDoc.
- The Room schema JSON for `AniListDatabase` (version 1) is not generated; the first `assembleDevelopmentDebug` writes it and it must be committed.
- The `structure` skill got only the planned §1 change (a feature with no screen omits `presentation/`); `tech-stack` is unchanged.
- Q-notes settled by the plan's recommendations: Details default tab Info; All Shows sort and sections stay on the SubsPlease title and search matches both; no manual match fix; no full staff screen; resolution on scroll only while *English titles* is on (Q17, Q19).
- `ParseTitleHintsUseCase` strips suffixes with a tail-recursive function (Detekt jump-count rule); `normalize` drops apostrophes.
- `AniListQueries.SEARCH` does not request `episodes` (the plan's §3.1 lists it); the scorer does not use it.
- Detekt was never run; only a manual 120-column check and an import-order script were applied.
