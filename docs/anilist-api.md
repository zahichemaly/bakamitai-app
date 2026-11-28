# AniList API Reference

BakaMitai enriches SubsPlease shows with data from AniList (`https://graphql.anilist.co`): titles, synopsis, score, genres, studios, airing, staff and cast. This file is the AniList counterpart of [api.md](api.md). What the app does with it is in [9-anilist.md](9-anilist.md).

> **Verified live on 2026-11-28** (from a home connection, POSTing the exact query texts of `AniListQueries.kt` with Node's `fetch`): the search, the 10-alias batched search, the details query with 25 characters and both voice-actor lists, a cast page, and the 400, 404 and 429 errors. Trimmed captures are the `*_live.json` fixtures and the three `error_*.json` bodies in `app/src/test/resources/anilist/`. What is still not verified is marked **(unverified)**.

---

## 1. Basics

- **Endpoint:** `POST https://graphql.anilist.co`, one URL for every query. **Read only, no auth**: the app never signs in, never sends a token, and never uses mutations (no list sync).
- **Request:** `Content-Type: application/json`, body `{"query": "<GraphQL text>", "variables": { … }}`. Send `Accept: application/json`. The shared app `HttpClient` (User-Agent `BakaMitai/<version> (Android)`) is reused with the absolute URL.
- **Response:** `application/json` (unlike SubsPlease, the content type is right), `{"data": { … }}`. Root keys are PascalCase (`Page`, `Media`), fields camelCase.
- **Errors (verified):** an unknown id is HTTP `404` with `{"errors":[{"message":"Not Found.","status":404,"locations":[{"line":1,"column":89}]}],"data":{"Media":null}}`; a missing variable is `400` with `{"errors":[{"message":"Variable \"$search\" of required type \"String!\" was not provided.","status":400}],"data":null}`; the rate limit is `429` with `{"data":null,"errors":[{"message":"Too Many Requests.","status":429}]}`. Because the shared client has `expectSuccess = true`, `404` becomes `DomainError.NotFound` and `429` `DomainError.RateLimited` through `safeApiCall`. A `200` with a non-empty `errors` array is still handled as `DomainError.InvalidData` (not seen live).
- **Terms of use (unverified):** AniList asks API users to credit it and not to hammer the service. The app shows "Data from AniList" with a link on the Info tab, and fetches only on Details, the Cast screen and (with *English titles* on) the visible window of a list.

## 2. Rate limits (verified)

| Item | Value (measured 2026-11-28) | How the app uses it |
|---|---|---|
| Limit | `X-RateLimit-Limit: 30` per minute per IP (the degraded limit; the nominal 90 was not in force) | the limiter's budget: 30 points in any 60 s |
| **Cost** | **one point per top-level field, not per HTTP request**: a single search costs 1, the batched search costs **1 per alias** (3 aliases took `Remaining` from 28 to 25, 10 aliases from 28 to 18), the details and cast queries cost 1 | the limiter charges a batch its alias count |
| Window | about 60 s: after 60 s idle, `Remaining` was back to 29 or 30 | the limiter's sliding 60 s window |
| Burst | 30 points spent within one second (three 10-alias batches) were all accepted | no extra burst rule |
| Headers | `X-RateLimit-Limit` and `X-RateLimit-Remaining` on every response | the limiter never assumes more points than `Remaining` says |
| 429 | sent on the request after `Remaining` hit 0, with `Retry-After: 59` and `X-RateLimit-Reset: <unix seconds>` | the limiter's back-off ([9-anilist.md §4.4](9-anilist.md#44-rate-limiter)) |

The limit is per IP: users behind a shared network (CGNAT, campus) can be limited by others. So a `429` is a normal state, not a bug: Details shows its error view with Retry, or the cached data. One response once reported `Remaining: 29` between two calls that reported 18 and 16, which looks like more than one counter behind the load balancer; the limiter only ever lowers its own count from the header, so that's harmless.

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

`perPage` = 10 (`AniListQueries.SEARCH` leaves out `episodes`, which the scorer doesn't use). Light on purpose: the fields are only what the scorer needs ([9-anilist.md §4.2](9-anilist.md#42-matching-a-show-to-anilist)). `sort: [SEARCH_MATCH]` is accepted and returns the franchise in relevance order: "Re:Zero kara Hajimeru Isekai Seikatsu" gave season 1, the OVAs, season 2 part 2, season 2, season 3, season 4 and the unreleased season 5 (verified).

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

Variables: `characterPage` 1, `characterPerPage` 25, `staffPerPage` 10. **Verified:** the query is accepted with 25 characters and both voice-actor lists (no complexity error) and returns 25 edges with `hasNextPage: true` for Re:Zero season 3 and One Piece; the response is about 19 to 28 KB.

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

The response is `{"data": {"r0": {"media": [...]}, "r1": {"media": [...]}, …}}`; decode by alias key. **Verified** with 10 aliases (`perPage: 5`): accepted, about 27 KB, and a title with no match is an empty `media` list (never `null`; the code still treats a missing or `null` alias as no candidates). No description, score, staff, characters or cover is requested. **Cost:** 10 rate-limit points, one per alias (§2), so a batch saves round trips, not budget.

## 4. Response shapes and quirks (verified)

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

(Shortened; the real captures are the `*_live.json` fixtures. Re:Zero season 3 is id 163134, finished, 16 episodes, studio "WHITE FOX".)

- **Everything but `id` can be `null`:** English title (many shows have none), synopsis, score, episodes (airing shows), season, dates, `nextAiringEpisode`. Decode every field as nullable.
- **`FuzzyDate`:** `year`, `month`, `day` are each nullable (`{ "year": 2026, "month": null, "day": null }` is valid). Never convert it to a `LocalDate` directly.
- **`description`:** a string with HTML-like markup: `<br>` (followed by a real `\n`, as in `"…<br><br>\n(Source: Crunchyroll) <br><br>\n\n<i>Note: …</i>"`), `<i>`, `<b>`, and often a "(Source: …)" line that need not be last. Converted to plain text in the presentation mapper.
- **`averageScore`:** integer 0-100.
- **`nextAiringEpisode`:** `null` for finished shows and shows with no announced schedule. `airingAt` is **unix seconds**. A cached value in the past is stale: hide it.
- **Enums (strings):** `format` TV, TV_SHORT, MOVIE, SPECIAL, OVA, ONA, MUSIC; `status` FINISHED, RELEASING, NOT_YET_RELEASED, CANCELLED, HIATUS; `season` WINTER, SPRING, SUMMER, FALL; character `role` MAIN, SUPPORTING, BACKGROUND. Map unknown values to `null`, never crash.
- **Voice actors:** `voiceActors(language: …)` is a list per edge, and a character can have none, or several, per language. The aliases `japanese` / `english` fetch both in one request. Show the first of each.
- **Images:** `image.large` is on `s4.anilist.co` (`…/anilistcdn/character/large/…`, `…/staff/large/…`); every character and actor of the captures had one. A missing image is `null` (or a "no image" default URL, unverified): show the person placeholder either way.
- **Staff `role`** is free text ("Original Story", "Director (eps 1-278)", "Character Design (eps 385-891)"). Show it as-is.
- **English voice actors** have `name.native: null`; a character can have none (2 of Re:Zero season 3's first 25) or up to 6 (One Piece). Japanese ones usually have one, sometimes 2 or 3.
- **An unreleased entry** has `season`, `seasonYear` and every `startDate` field `null`, and often no English title.
- **Characters can repeat** across edges (one edge per role/media entry): de-duplicate by `node.id`, keeping the first.
- **A search for a franchise returns every entry** (seasons, movies, specials, OVAs). Telling them apart is the matcher's job.
