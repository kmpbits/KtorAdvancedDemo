package com.kmpbits.ktoradvanceddemo.network

/**
 * Holds an access/refresh token pair.
 */
data class TokenPair(
    val accessToken: String,
    val refreshToken: String
)

/**
 * Contract for reading and refreshing tokens.
 * In a real app this wraps DataStore, a database, or encrypted prefs.
 * The implementation must be concurrency-safe — Ktor's Auth plugin can call
 * refreshTokens from any coroutine context.
 */
interface TokenStorage {
    suspend fun getAccessToken(): TokenPair?
    suspend fun refresh(refreshToken: String?): TokenPair?
}

/**
 * Fake implementation used by the demo.
 * Simulates a valid token that can be "refreshed" on demand.
 */
class FakeTokenStorage : TokenStorage {
    private var callCount = 0

    override suspend fun getAccessToken(): TokenPair {
        callCount++
        return TokenPair(
            accessToken = "demo-access-token-$callCount",
            refreshToken = "demo-refresh-token"
        )
    }

    override suspend fun refresh(refreshToken: String?): TokenPair {
        return TokenPair(
            accessToken = "refreshed-access-token",
            refreshToken = "refreshed-refresh-token"
        )
    }
}
