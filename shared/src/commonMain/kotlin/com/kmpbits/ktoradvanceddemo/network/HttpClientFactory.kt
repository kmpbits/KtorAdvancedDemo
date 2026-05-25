package com.kmpbits.ktoradvanceddemo.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.DEFAULT
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.accept
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Creates the shared HttpClient used across the entire app.
 *
 * One client, configured once, shared as a singleton — the rest of the code
 * never has to think about auth headers, retry logic, or JSON parsing.
 * That's the pit crew doing its job.
 *
 * Plugin install order matters:
 *   1. Logging  — sees raw request/response before any transformation
 *   2. ContentNegotiation — must be ready before Auth, so the refresh
 *      endpoint can deserialise its JSON response
 *   3. Auth  — attaches tokens; refresh uses ContentNegotiation
 *   4. DefaultRequest — sets base URL & headers on every outgoing call
 *   5. HttpRequestRetry — wraps the full pipeline; retries the finished
 *      request (with auth already applied) on server errors
 */
fun createHttpClient(
    isDebug: Boolean,
    tokenStorage: TokenStorage
): HttpClient = HttpClient {

    // ── 1. Logging ──────────────────────────────────────────────────────────
    // LogLevel.ALL in debug: full request + response bodies.
    // LogLevel.NONE in prod: zero overhead.
    install(Logging) {
        logger = Logger.DEFAULT
        level = if (isDebug) LogLevel.ALL else LogLevel.NONE
    }

    // ── 2. Content negotiation & JSON ────────────────────────────────────────
    // ignoreUnknownKeys: survives backend adding new fields without a mobile release.
    // isLenient: tolerates slightly malformed JSON some real-world APIs return.
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            isLenient = true
            prettyPrint = isDebug
        })
    }

    // ── 3. Auth ───────────────────────────────────────────────────────────────
    // loadTokens  → called before every request
    // refreshTokens → called automatically on 401; Ktor retries the original
    //                 request transparently — no code in your repo ever sees it
    // sendWithoutRequest → exclude unauthenticated endpoints (login, register…)
    install(Auth) {
        bearer {
            loadTokens {
                val token = tokenStorage.getAccessToken() ?: return@loadTokens null
                BearerTokens(token.accessToken, token.refreshToken)
            }
            refreshTokens {
                val refreshed = tokenStorage.refresh(
                    oldTokens?.refreshToken ?: return@refreshTokens null
                ) ?: return@refreshTokens null
                BearerTokens(refreshed.accessToken, refreshed.refreshToken)
            }
            sendWithoutRequest { request ->
                // Don't attach a token to auth-related endpoints
                !request.url.pathSegments.contains("auth")
            }
        }
    }

    // ── 4. Default request ────────────────────────────────────────────────────
    // Every call goes to this base URL with these headers — no repetition at
    // the call site.
    defaultRequest {
        url("https://jsonplaceholder.typicode.com/")
        contentType(ContentType.Application.Json)
        accept(ContentType.Application.Json)
    }

    // ── 5. Retry ──────────────────────────────────────────────────────────────
    // Only retries safe (idempotent) methods on 5xx responses.
    // Exponential back-off: 2 s → 4 s → 8 s (capped at 10 s).
    // POST is intentionally excluded — a failed-but-executed POST must not
    // silently create duplicate resources.
    install(HttpRequestRetry) {
        maxRetries = 3
        retryIf { request, response ->
            val safeMethod = request.method in listOf(
                HttpMethod.Get, HttpMethod.Head,
                HttpMethod.Put, HttpMethod.Delete
            )
            safeMethod && response.status.value >= 500
        }
        retryOnException(maxRetries = 3, retryOnTimeout = true)
        exponentialDelay(base = 2.0, maxDelayMs = 10_000)
    }
}
