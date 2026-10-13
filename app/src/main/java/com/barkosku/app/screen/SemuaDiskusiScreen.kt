package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.barkosku.app.data.isoTimestampToRelativeDay
import com.barkosku.app.data.supabase
import com.barkosku.app.model.DiscussionMessage
import com.barkosku.app.model.DiscussionRepository
import com.barkosku.app.model.DiscussionThread
import com.barkosku.app.model.ItemRepository
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun SemuaDiskusiScreen(
    itemId: String,
    onNavigateBack: () -> Unit,
    onNavigateToDiskusi: () -> Unit = {},
) {
    var threads by remember { mutableStateOf<List<DiscussionThread>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var replyingToId by remember { mutableStateOf<String?>(null) }
    var sellerId by remember { mutableStateOf<String?>(null) }
    val currentUserId = remember { supabase.auth.currentUserOrNull()?.id }
    val coroutineScope = rememberCoroutineScope()

    suspend fun refresh() {
        threads = DiscussionRepository.getDiscussionThreads(itemId)
    }

    LaunchedEffect(itemId) {
        isLoading = true
        sellerId = ItemRepository.getItemDetail(itemId)?.sellerId
        refresh()
        isLoading = false
    }

    fun sendReply(questionId: String, content: String) {
        coroutineScope.launch {
            try {
                DiscussionRepository.postReply(itemId, questionId, content)
                replyingToId = null
                refresh()
            } catch (_: Exception) {
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Text(
                        text = "Diskusi Produk",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                OutlinedButton(
                    onClick = onNavigateToDiskusi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("Tulis Pertanyaan Baru")
                }
            }
        }
    ) { innerPadding ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            threads.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada diskusi untuk produk ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            else -> LazyColumn(modifier = Modifier.padding(innerPadding)) {
                items(threads, key = { it.question.id }) { thread ->
                    Column {
                        DiscussionQuestionPreview(thread.question)
                        thread.replies.forEach { reply ->
                            DiscussionReplyItem(
                                reply,
                                isFromSeller = reply.userId == sellerId,
                                modifier = Modifier.padding(start = 48.dp, end = 24.dp, bottom = 12.dp)
                            )
                        }
                        if (currentUserId != null && currentUserId == sellerId) {
                            if (replyingToId == thread.question.id) {
                                ReplyComposer(
                                    modifier = Modifier.padding(start = 48.dp, end = 24.dp, bottom = 12.dp),
                                    onCancel = { replyingToId = null },
                                    onSend = { content -> sendReply(thread.question.id, content) }
                                )
                            } else {
                                TextButton(
                                    onClick = { replyingToId = thread.question.id },
                                    modifier = Modifier.padding(start = 40.dp)
                                ) {
                                    Text("Balas", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Divider(modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun DiscussionReplyItem(reply: DiscussionMessage, isFromSeller: Boolean = false, modifier: Modifier = Modifier) {
    Row(modifier = modifier) {
        SellerLogoImage(
            logoUrl = reply.authorPhotoUrl,
            contentDescription = null,
            modifier = Modifier.size(28.dp).clip(CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = reply.authorName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                if (isFromSeller) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Penjual",
                        style = MaterialTheme.typography.labelSmall,
                        color = BluePrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (reply.createdAt != null) {
                    Text(
                        text = " · ${isoTimestampToRelativeDay(reply.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
            Text(
                text = reply.content,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun ReplyComposer(
    modifier: Modifier = Modifier,
    onCancel: () -> Unit,
    onSend: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    Column(modifier = modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Tulis balasan...") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        Row(modifier = Modifier.padding(top = 4.dp)) {
            TextButton(onClick = onCancel) {
                Text("Batal")
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = { if (text.isNotBlank()) onSend(text) },
                enabled = text.isNotBlank(),
                shape = MaterialTheme.shapes.small
            ) {
                Text("Kirim")
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SemuaDiskusiScreen2() {
    BarkoskuTheme {
        SemuaDiskusiScreen(itemId = "", onNavigateBack = {})
    }
}
