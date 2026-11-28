package com.zc.bakamitai.feature.anilist.data.remote

import com.zc.bakamitai.common.data.network.appJson
import com.zc.bakamitai.common.data.network.createHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** A JSON response like AniList's (`application/json`, unlike SubsPlease's `text/html`). */
fun MockRequestHandleScope.aniListResponse(
    content: String,
    status: HttpStatusCode = HttpStatusCode.OK,
    vararg headers: Pair<String, String>,
): HttpResponseData = respond(
    content = content,
    status = status,
    headers = Headers.build {
        append(HttpHeaders.ContentType, "application/json; charset=utf-8")
        headers.forEach { (name, value) -> append(name, value) }
    },
)

/** A client over a [MockEngine] that records its requests in [requests] and answers with [answer]. */
fun mockAniListClient(
    requests: MutableList<HttpRequestData> = mutableListOf(),
    answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
): HttpClient = createHttpClient(
    json = appJson,
    userAgent = "test",
    engine = MockEngine { request ->
        requests += request
        answer(request)
    },
)

/** The JSON body a recorded request carried. */
fun HttpRequestData.jsonBody(): JsonObject = Json.parseToJsonElement((body as TextContent).text).jsonObject

/** The GraphQL variable [name] of a recorded request, as text. */
fun HttpRequestData.variable(name: String): String =
    jsonBody().getValue("variables").jsonObject.getValue(name).jsonPrimitive.content
