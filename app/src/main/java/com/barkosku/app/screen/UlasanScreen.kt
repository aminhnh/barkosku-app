package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.barkosku.app.R
import com.barkosku.app.data.supabase
import com.barkosku.app.model.Review
import com.barkosku.app.model.ReviewRepository
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import com.barkosku.app.ui.theme.Shapes
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun UlasanScreen(onNavigateBack: () -> Unit) {
    var searchText by remember { mutableStateOf("") }
    var committedSearchText by remember { mutableStateOf("") }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var respondTarget by remember { mutableStateOf<Review?>(null) }
    var isSubmittingResponse by remember { mutableStateOf(false) }
    var responseError by remember { mutableStateOf<String?>(null) }
    var statusFilterIndex by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val sellerId = supabase.auth.currentUserOrNull()?.id ?: return@LaunchedEffect
        reviews = ReviewRepository.getReviewsForSeller(sellerId)
    }

    val displayedReviews = reviews
        .filter { it.itemTitle.contains(committedSearchText, ignoreCase = true) }
        .filter {
            when (statusFilterIndex) {
                1 -> it.sellerResponse.isNullOrBlank()
                2 -> !it.sellerResponse.isNullOrBlank()
                else -> true
            }
        }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AuthTopAppBar(
                currentScreenTitle = R.string.page_title_ulasan,
                authTopAppBarType = AuthTopAppBarType.PageTitle,
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(innerPadding)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    CustomSearchBar(
                        searchText = searchText,
                        placeholder = "Cari Iklan",
                        onSearchTextChange = { searchText = it },
                        onSearch = { committedSearchText = it },
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SmallDropdownMenu(
                        label = "Semua",
                        items = listOf("Semua", "Belum Direspon", "Sudah Direspon"),
                        selectedIndex = statusFilterIndex,
                        onItemSelected = { index, _ -> statusFilterIndex = index },
                    )
                }
            }

            if (reviews.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada ulasan untuk produkmu",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp)
                    )
                }
            } else if (displayedReviews.isEmpty()) {
                item {
                    Text(
                        text = "Tidak ada ulasan yang cocok dengan pencarian/filter ini",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp)
                    )
                }
            } else {
                items(displayedReviews, key = { it.id }) { review ->
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    ReviewListItem(review, onPerbaruiClick = { respondTarget = review })
                }
            }
        }
    }

    val pendingRespond = respondTarget
    if (pendingRespond != null) {
        RespondReviewDialog(
            initialText = pendingRespond.sellerResponse.orEmpty(),
            isSubmitting = isSubmittingResponse,
            errorMessage = responseError,
            onDismiss = { respondTarget = null; responseError = null },
            onSubmit = { response ->
                if (isSubmittingResponse) return@RespondReviewDialog
                isSubmittingResponse = true
                responseError = null
                scope.launch {
                    try {
                        ReviewRepository.respondToReview(pendingRespond.id, response)
                        reviews = reviews.map {
                            if (it.id == pendingRespond.id) it.copy(sellerResponse = response) else it
                        }
                        respondTarget = null
                    } catch (e: Exception) {
                        responseError = "Gagal mengirim respon. Silakan coba lagi."
                    }
                    isSubmittingResponse = false
                }
            }
        )
    }
}

@Composable
private fun ReviewListItem(review: Review, onPerbaruiClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Text(
            text = review.itemTitle,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            repeat(5) { starIndex ->
                Icon(
                    imageVector = if (starIndex < review.rating) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = null,
                    tint = Color(0xFFFFC107),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = "  •  ${review.createdAt.orEmpty().take(10)}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!review.comment.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = review.comment,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        ItemPhotoImage(
            photoUrl = review.itemPhotoUrl,
            contentDescription = null,
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(8.dp))
        )
        if (review.sellerResponse != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Respon Penjual: ${review.sellerResponse}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onPerbaruiClick,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, BluePrimary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary)
        ) {
            Text("Perbarui", fontSize = 13.sp)
        }
    }
}

@Composable
private fun RespondReviewDialog(
    initialText: String,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var response by remember { mutableStateOf(initialText) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = Shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Respon Ulasan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    placeholder = { Text("Tulis respon untuk pembeli") },
                    shape = Shapes.small,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        color = RedTertiary,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onSubmit(response) },
                    enabled = !isSubmitting && response.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                    shape = Shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isSubmitting) "Mengirim..." else "Kirim",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun UlasanScreen2() {
    BarkoskuTheme {
        UlasanScreen(onNavigateBack = {})
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun UlasanScreenPreview() {
    UlasanScreen2()
}
