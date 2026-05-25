package com.kmpbits.ktoradvanceddemo.network

import com.kmpbits.ktoradvanceddemo.model.Post
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class PostsRepository(private val client: HttpClient) {

    /**
     * Fetches the first [limit] posts from JSONPlaceholder.
     * The URL is relative — defaultRequest supplies the base.
     */
    suspend fun getPosts(limit: Int = 10): List<Post> =
        client.get("posts") {
            parameter("_limit", limit)
        }.body()
}
