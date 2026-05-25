package com.kmpbits.ktoradvanceddemo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kmpbits.ktoradvanceddemo.model.Post
import com.kmpbits.ktoradvanceddemo.network.FakeTokenStorage
import com.kmpbits.ktoradvanceddemo.network.PostsRepository
import com.kmpbits.ktoradvanceddemo.network.createHttpClient
import kotlinx.coroutines.launch

// ── Colours ───────────────────────────────────────────────────────────────────
private val KtorPurple = Color(0xFF7F52FF)
private val DarkBg = Color(0xFF1A1A2E)
private val CardBg = Color(0xFF16213E)
private val ChipGreen = Color(0xFF00B896)
private val TextPrimary = Color(0xFFE0E0E0)
private val TextSecondary = Color(0xFF9E9E9E)

// ── Sealed UI state ────────────────────────────────────────────────────────────
private sealed interface PostsState {
    data object Idle : PostsState
    data object Loading : PostsState
    data class Success(val posts: List<Post>) : PostsState
    data class Error(val message: String) : PostsState
}

@Composable
fun App() {
    // Debug toggle drives Ktor LogLevel — recreate client when it changes
    var isDebug by remember { mutableStateOf(true) }
    val client = remember(isDebug) {
        createHttpClient(isDebug = isDebug, tokenStorage = FakeTokenStorage())
    }
    val repository = remember(client) { PostsRepository(client) }

    var postsState by remember { mutableStateOf<PostsState>(PostsState.Idle) }
    val scope = rememberCoroutineScope()

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = KtorPurple,
            background = DarkBg,
            surface = CardBg,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = DarkBg
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .safeContentPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Header() }

                item { PluginStatusCard() }

                item {
                    ControlsCard(
                        isDebug = isDebug,
                        onToggle = { isDebug = it },
                        isLoading = postsState is PostsState.Loading,
                        onFetch = {
                            scope.launch {
                                postsState = PostsState.Loading
                                postsState = try {
                                    PostsState.Success(repository.getPosts(limit = 10))
                                } catch (e: Exception) {
                                    PostsState.Error(e.message ?: "Unknown error")
                                }
                            }
                        }
                    )
                }

                when (val state = postsState) {
                    PostsState.Idle -> item { IdlePlaceholder() }
                    PostsState.Loading -> item { LoadingIndicator() }
                    is PostsState.Error -> item { ErrorCard(state.message) }
                    is PostsState.Success -> {
                        item {
                            Text(
                                "✅ ${state.posts.size} posts fetched",
                                color = ChipGreen,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        items(state.posts) { post -> PostCard(post) }
                    }
                }
            }
        }
    }
}

// ── Composables ───────────────────────────────────────────────────────────────

@Composable
private fun Header() {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            "🏎️ The Pit Crew",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = KtorPurple
        )
        Text(
            "Advanced Ktor Client · KMP Demo",
            fontSize = 13.sp,
            color = TextSecondary
        )
    }
}

@Composable
private fun PluginStatusCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "CREW ACTIVE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(10.dp))
            val plugins = listOf(
                "📋" to "Logging",
                "🔄" to "ContentNegotiation",
                "🔐" to "Auth (Bearer)",
                "🌐" to "DefaultRequest",
                "🔁" to "HttpRequestRetry"
            )
            plugins.forEachIndexed { index, (icon, name) ->
                PluginRow(icon = icon, name = name)
                if (index < plugins.lastIndex) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.06f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PluginRow(icon: String, name: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 16.sp)
        Spacer(Modifier.width(10.dp))
        Text(name, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier
                .background(ChipGreen.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text("active", color = ChipGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ControlsCard(
    isDebug: Boolean,
    onToggle: (Boolean) -> Unit,
    isLoading: Boolean,
    onFetch: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Debug Mode", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (isDebug) "LogLevel.ALL — full request/response" else "LogLevel.NONE — silent",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = isDebug,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = KtorPurple,
                        checkedTrackColor = KtorPurple.copy(alpha = 0.4f)
                    )
                )
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onFetch,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = KtorPurple),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (isLoading) "Fetching…" else "Fetch Posts from JSONPlaceholder")
            }

            Spacer(Modifier.height(6.dp))
            Text(
                "GET /posts · Bearer header attached · Retry on 5xx",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun IdlePlaceholder() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("Hit the button to fire the first lap 🏁", color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun LoadingIndicator() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = KtorPurple)
    }
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3D0000)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            "❌ $message",
            color = Color(0xFFFF6B6B),
            modifier = Modifier.padding(16.dp),
            fontSize = 14.sp
        )
    }
}

@Composable
private fun PostCard(post: Post) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(KtorPurple.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "#${post.id}",
                        color = KtorPurple,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    post.title.replaceFirstChar { it.uppercaseChar() },
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                post.body,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )
        }
    }
}
