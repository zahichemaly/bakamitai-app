# AniList API Reference

BakaMitai enriches SubsPlease shows with data from AniList (`https://graphql.anilist.co`): titles, synopsis, score, genres, studios, airing, staff and cast. This file is the AniList counterpart of [api.md](api.md). What the app does with it is in [9-anilist.md](9-anilist.md).

> **Nothing in this file has been verified live.** It was written on 2026-11-28 from AniList's public documentation as known to the author, in a sandbox that cannot reach `anilist.co`. Every claim is marked **(unverified)** where a wrong guess would change the code. **First implementation step: run the three queries below against the real API, replace the hand-written fixtures with real captures, and fix this file** ([9-anilist.md §8](9-anilist.md#8-implementation-steps), step 1).

---

## 1. Basics

- **Endpoint:** `POST https://graphql.anilist.co`, one URL for every query. **Read only, no auth**: the app never signs in, never sends a token, and never uses mutations (no list sync).
- **Request:** `Content-Type: application/json`, body `{"query": "<GraphQL text>", "variables": { … }}`. Send `Accept: application/json`. The shared app `HttpClient` (User-Agent `BakaMitai/<version> (Android)`) is reused with the absolute URL.
- **Response:** `application/json` (unlike SubsPlease, the content type is right), `{"data": { … }}`. Root keys are PascalCase (`Page`, `Media`), fields camelCase.
- **Errors (unverified):** a failed query returns a non-2xx status and `{"errors":[{"message":"Not Found.","status":404,"locations":[…]}],"data":{"Media":null}}`. Validation errors are `400`. Because the shared client has `expectSuccess = true`, `404` becomes `DomainError.NotFound` and `429` `DomainError.RateLimited` through `safeApiCall`. A `200` with a non-empty `errors` array and `data: null` is possible too: treat it as `DomainError.InvalidData`.
- **Terms of use (unverified):** AniList asks API users to credit it and not to hammer the service. The app shows "Data from AniList" with a link on the Info tab and sends no request until a show's Details is opened.

## 2. Rate limits (unverified)

| Item | Value | How the app uses it |
|---|---|---|
| Nominal limit | 90 requests per minute per IP | not relied on |
| Degraded limit | 30 requests per minute per IP, the value the docs have stated since 2020 | the design target: one request per 2 s, burst of 2 |
| Burst limiter | exists besides the per-minute limit; size not documented | a burst of at most 2 |
| Headers | `X-RateLimit-Limit`, `X-RateLimit-Remaining` on every response | `Remaining` of 0 is treated like a 429 |
| 429 | `Retry-After: <seconds>` and `X-RateLimit-Reset: <unix seconds>`; the IP is blocked for about a minute | the limiter's back-off ([9-anilist.md §4.4](9-anilist.md#44-rate-limiter)) |

The limit is per IP: users behind a shared network (CGNAT, campus) can be limited by others. So a `429` is a normal state, not a bug: Details shows its error view with Retry, or the cached data.

## 3. Queries

Constants in `feature/anilist/data/remote/AniListQueries.kt`. Each Details open sends **at most** one search (only for a show never matched) and one media query; the cast screen sends one query per extra page; list screens send the batched search of §3.4, only while *English titles* is on.

### 3.1 Candidate search

```graphql
query ($search: String!, $perPage: Int!) {
  Page(page: 1, perPage: $perPage) {
    media(search: $search, type: ANIME, sort: [SEARCH_MATCH]) {
      id
      idMal
      title { romaji english native }
      synonyms
      format
      status
      season
      seasonYear
      episodes
      startDate { year month day }
    }
  }
}
```

`perPage` = 10. Light on purpose: the fields are only what the scorer needs ([9-anilist.md §4.2](9-anilist.md#42-matching-a-show-to-anilist)). `sort: [SEARCH_MATCH]` is the relevance order (unverified; `search` alone sorts by relevance too).

### 3.2 Show details (one request, "everything")

```graphql
query ($id: Int!, $characterPage: Int!, $characterPerPage: Int!, $staffPerPage: Int!) {
  Media(id: $id, type: ANIME) {
    id
    siteUrl
    title { romaji english native }
    description(asHtml: false)
    format
    status
    episodes
    season
    seasonYear
    startDate { year month day }
    endDate { year month day }
    averageScore
    genres
    studios(isMain: true) { nodes { id name } }
    nextAiringEpisode { episode airingAt }
    staff(sort: [RELEVANCE, ID], page: 1, perPage: $staffPerPage) {
      edges { role node { id name { full native } image { large } } }
    }
    characters(sort: [ROLE, RELEVANCE, ID], page: $characterPage, perPage: $characterPerPage) {
      pageInfo { currentPage hasNextPage }
      edges {
        role
        node { id name { full native } image { large } }
        japanese: voiceActors(language: JAPANESE) { id name { full native } image { large } }
        english: voiceActors(language: ENGLISH) { id name { full native } image { large } }
      }
    }
  }
}
```

Variables: `characterPage` 1, `characterPerPage` 25 (the connection's page size cap, unverified), `staffPerPage` 10. **Complexity risk (unverified):** AniList rejects queries over a complexity limit (500 is the figure the author remembers). 25 characters × 2 voice-actor lists may exceed it. If the live call is refused, lower `characterPerPage` (the cast screen's page size follows the same constant) before touching the design.

### 3.3 One page of characters (cast screen, pages 2 and later)

```graphql
query ($id: Int!, $page: Int!, $perPage: Int!) {
  Media(id: $id, type: ANIME) {
    characters(sort: [ROLE, RELEVANCE, ID], page: $page, perPage: $perPage) {
      pageInfo { currentPage hasNextPage }
      edges { role node { … } japanese: voiceActors(language: JAPANESE) { … } english: voiceActors(language: ENGLISH) { … } }
    }
  }
}
```

The same selection as in §3.2, `perPage` = the same 25. Page 1 never goes out: it came with the details.

### 3.4 Batched light search (list screens)

One request resolves up to `BATCH_SIZE` (10) titles with GraphQL aliases and one variable per title; built by `AniListQueries.batchSearch(count)`:

```graphql
query ($s0: String!, $s1: String!, … $s9: String!) {
  r0: Page(page: 1, perPage: 5) { media(search: $s0, type: ANIME, sort: [SEARCH_MATCH]) { ...Light } }
  r1: Page(page: 1, perPage: 5) { media(search: $s1, type: ANIME, sort: [SEARCH_MATCH]) { ...Light } }
  …
}
fragment Light on Media { id idMal title { romaji english native } synonyms format status season seasonYear startDate { year } }
```

The response is `{"data": {"r0": {"media": [...]}, "r1": {"media": [...]}, …}}`; decode by alias key, and a missing or `null` alias means no candidates for that title. No description, score, staff, characters or cover is requested. **Unverified:** that AniList accepts this many aliases within its complexity limit, and that one failing alias does not fail the whole request. Lower `BATCH_SIZE` (or `perPage`) if the live call is refused.

## 4. Response shapes and quirks (unverified)

```json
{
  "data": {
    "Media": {
      "id": 108632,
      "siteUrl": "https://anilist.co/anime/108632",
      "title": { "romaji": "Re:Zero kara Hajimeru Isekai Seikatsu 2nd Season", "english": "Re:ZERO -Starting Life in Another World- Season 2", "native": "Re:ゼロから始める異世界生活 第2期" },
      "description": "Natsuki Subaru ... <br><br>(Source: Crunchyroll)",
      "format": "TV", "status": "FINISHED", "episodes": 25, "season": "SUMMER", "seasonYear": 2020,
      "startDate": { "year": 2020, "month": 7, "day": 8 }, "endDate": { "year": 2021, "month": 1, "day": 27 },
      "averageScore": 84, "genres": ["Drama", "Fantasy", "Psychological", "Thriller"],
      "studios": { "nodes": [{ "id": 103, "name": "White Fox" }] },
      "nextAiringEpisode": null,
      "staff": { "edges": [{ "role": "Original Creator", "node": { "id": 1, "name": { "full": "…", "native": "…" }, "image": { "large": "https://s4.anilist.co/…" } } }] },
      "characters": { "pageInfo": { "currentPage": 1, "hasNextPage": true }, "edges": [ { "role": "MAIN", "node": { … }, "japanese": [ { … } ], "english": [ { … } ] } ] }
    }
  }
}
```

(The ids and values above are illustrative, not captured.)

- **Everything but `id` can be `null`:** English title (many shows have none), synopsis, score, episodes (airing shows), season, dates, `nextAiringEpisode`. Decode every field as nullable.
- **`FuzzyDate`:** `year`, `month`, `day` are each nullable (`{ "year": 2026, "month": null, "day": null }` is valid). Never convert it to a `LocalDate` directly.
- **`description`:** a string with HTML-like markup: `<br>`, `<i>`, `<b>`, and often a trailing "(Source: …)" line. Converted to plain text in the presentation mapper.
- **`averageScore`:** integer 0-100.
- **`nextAiringEpisode`:** `null` for finished shows and shows with no announced schedule. `airingAt` is **unix seconds**. A cached value in the past is stale: hide it.
- **Enums (strings):** `format` TV, TV_SHORT, MOVIE, SPECIAL, OVA, ONA, MUSIC; `status` FINISHED, RELEASING, NOT_YET_RELEASED, CANCELLED, HIATUS; `season` WINTER, SPRING, SUMMER, FALL; character `role` MAIN, SUPPORTING, BACKGROUND. Map unknown values to `null`, never crash.
- **Voice actors:** `voiceActors(language: …)` is a list per edge, and a character can have none, or several, per language. The aliases `japanese` / `english` fetch both in one request. Show the first of each.
- **Images:** `image.large` is on `s4.anilist.co`; Coil loads it with the shared Ktor engine. A missing image is `null` (or a "no image" default URL, unverified): show the person placeholder either way.
- **Staff `role`** is free text ("Director", "Series Composition", "Character Design (Eps 1-12)"). Show it as-is.
- **Characters can repeat** across edges (one edge per role/media entry): de-duplicate by `node.id`, keeping the first.
- **A search for a franchise returns every entry** (seasons, movies, specials, OVAs). Telling them apart is the matcher's job.
