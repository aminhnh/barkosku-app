package com.barkosku.app.screen

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.emoji2.emojipicker.EmojiPickerView
import coil.compose.AsyncImage
import com.barkosku.app.data.MAX_CHAT_MESSAGE_LENGTH
import com.barkosku.app.data.formatRupiah
import com.barkosku.app.data.supabase
import com.barkosku.app.data.toDisplayLabel
import com.barkosku.app.model.ChatRepository
import com.barkosku.app.model.ConversationThread
import com.barkosku.app.model.ItemReference
import com.barkosku.app.model.Message
import com.barkosku.app.model.Offer
import com.barkosku.app.model.OfferStatus
import com.barkosku.app.model.ReviewRepository
import com.barkosku.app.model.toOfferErrorMessage
import com.barkosku.app.model.toReviewErrorMessage
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.barkosku.app.ui.theme.RedTertiary
import com.barkosku.app.ui.theme.Shapes
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun SellerChatScreen(
    conversationId: String,
    onNavigateBack: () -> Unit,
    onItemClick: (String) -> Unit = {},
    onSellerProfileClick: (String) -> Unit = {},
) {
    var isLoading by remember { mutableStateOf(true) }
    var thread by remember { mutableStateOf<ConversationThread?>(null) }
    var isProcessingOffer by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var acceptTarget by remember { mutableStateOf<Offer?>(null) }
    var denyTarget by remember { mutableStateOf<Offer?>(null) }
    var editOfferTarget by remember { mutableStateOf<Offer?>(null) }
    var isSubmittingOfferEdit by remember { mutableStateOf(false) }
    var offerEditError by remember { mutableStateOf<String?>(null) }
    var messageText by remember { mutableStateOf("") }
    var isSendingMessage by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var reviewTarget by remember { mutableStateOf<Offer?>(null) }
    var isSubmittingReview by remember { mutableStateOf(false) }
    var reviewError by remember { mutableStateOf<String?>(null) }
    var reviewedOfferId by remember { mutableStateOf<String?>(null) }
    val currentUserId = remember { supabase.auth.currentUserOrNull()?.id }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val messageFieldFocusRequester = remember { FocusRequester() }

    fun sendMessage() {
        val content = messageText.trim()
        if (content.isEmpty() || isSendingMessage) return
        isSendingMessage = true
        actionError = null
        scope.launch {
            try {
                ChatRepository.sendMessage(conversationId, content)
                messageText = ""
                thread = ChatRepository.getConversationThread(conversationId)
            } catch (e: Exception) {
                actionError = "Gagal mengirim pesan. Silakan coba lagi."
            }
            isSendingMessage = false
        }
    }

    fun cancelOffer(offer: Offer) {
        if (isProcessingOffer) return
        isProcessingOffer = true
        actionError = null
        scope.launch {
            try {
                ChatRepository.cancelOffer(offer.id)
                thread = ChatRepository.getConversationThread(conversationId)
            } catch (e: Exception) {
                actionError = e.toOfferErrorMessage()
            }
            isProcessingOffer = false
        }
    }

    LaunchedEffect(conversationId) {
        isLoading = true
        thread = ChatRepository.getConversationThread(conversationId)
        isLoading = false
        ChatRepository.markConversationRead(conversationId)
    }

    LaunchedEffect(thread) {
        val latestOffer = thread?.offers?.lastOrNull()
        reviewedOfferId = if (
            latestOffer != null &&
            !thread!!.isSelling &&
            latestOffer.status == OfferStatus.ACCEPTED &&
            ReviewRepository.getReviewForOffer(latestOffer.id) != null
        ) {
            latestOffer.id
        } else {
            null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, conversationId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    thread = ChatRepository.getConversationThread(conversationId)
                    ChatRepository.markConversationRead(conversationId)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pendingAccept = acceptTarget
    if (pendingAccept != null) {
        TerimaTawaranDialog(
            onDismiss = { acceptTarget = null },
            onConfirm = {
                acceptTarget = null
                isProcessingOffer = true
                actionError = null
                scope.launch {
                    try {
                        ChatRepository.acceptOffer(pendingAccept.id)
                        thread = ChatRepository.getConversationThread(conversationId)
                    } catch (e: Exception) {
                        actionError = e.toOfferErrorMessage()
                    }
                    isProcessingOffer = false
                }
            }
        )
    }

    val pendingDeny = denyTarget
    if (pendingDeny != null) {
        TolakTawaranDialog(
            onDismiss = { denyTarget = null },
            onConfirm = {
                denyTarget = null
                isProcessingOffer = true
                actionError = null
                scope.launch {
                    try {
                        ChatRepository.denyOffer(pendingDeny.id)
                        thread = ChatRepository.getConversationThread(conversationId)
                    } catch (e: Exception) {
                        actionError = e.toOfferErrorMessage()
                    }
                    isProcessingOffer = false
                }
            }
        )
    }

    val pendingReview = reviewTarget
    if (pendingReview != null) {
        BeriUlasanDialog(
            isSubmitting = isSubmittingReview,
            errorMessage = reviewError,
            onDismiss = { reviewTarget = null; reviewError = null },
            onSubmit = { rating, comment ->
                if (isSubmittingReview) return@BeriUlasanDialog
                isSubmittingReview = true
                reviewError = null
                scope.launch {
                    try {
                        ReviewRepository.createReview(
                            offerId = pendingReview.id,
                            itemId = pendingReview.itemId,
                            sellerId = pendingReview.sellerId,
                            rating = rating,
                            comment = comment,
                        )
                        reviewedOfferId = pendingReview.id
                        reviewTarget = null
                    } catch (e: Exception) {
                        reviewError = e.toReviewErrorMessage()
                    }
                    isSubmittingReview = false
                }
            }
        )
    }

    val pendingEdit = editOfferTarget
    if (pendingEdit != null) {
        val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { editOfferTarget = null },
            sheetState = editSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            OfferBottomSheetContent(
                productPrice = thread?.itemPriceRaw ?: pendingEdit.amount,
                initialAmount = pendingEdit.amount,
                maxOffer = thread?.itemMaxOffer,
                isSubmitting = isSubmittingOfferEdit,
                errorMessage = offerEditError,
                submitLabel = "Ubah Tawaran",
                submittingLabel = "Menyimpan...",
                onDismiss = { editOfferTarget = null },
                onCreateOffer = { amount ->
                    if (isSubmittingOfferEdit) return@OfferBottomSheetContent
                    isSubmittingOfferEdit = true
                    offerEditError = null
                    scope.launch {
                        try {
                            ChatRepository.updateOffer(pendingEdit.id, amount)
                            editOfferTarget = null
                            thread = ChatRepository.getConversationThread(conversationId)
                        } catch (e: Exception) {
                            offerEditError = e.toOfferErrorMessage()
                        }
                        isSubmittingOfferEdit = false
                    }
                }
            )
        }
    }

    BackHandler(enabled = showEmojiPicker) {
        showEmojiPicker = false
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            SellerChatTopBar(
                counterpartName = thread?.counterpartName ?: "",
                onNavigateBack = onNavigateBack,
                onNameClick = thread?.let { currentThread ->
                    if (!currentThread.isSelling) {
                        { onSellerProfileClick(currentThread.sellerId) }
                    } else {
                        null
                    }
                },
            )
        },
        bottomBar = {
            ChatInputBar(
                text = messageText,
                onTextChange = { if (it.length <= MAX_CHAT_MESSAGE_LENGTH) messageText = it },
                onSend = { sendMessage() },
                showEmojiPicker = showEmojiPicker,
                onEmojiClick = {
                    if (showEmojiPicker) {
                        showEmojiPicker = false
                        messageFieldFocusRequester.requestFocus()
                    } else {
                        focusManager.clearFocus()
                        showEmojiPicker = true
                    }
                },
                onEmojiSelected = { emoji ->
                    if (messageText.length + emoji.length <= MAX_CHAT_MESSAGE_LENGTH) messageText += emoji
                },
                onFieldFocused = { showEmojiPicker = false },
                focusRequester = messageFieldFocusRequester,
                isSending = isSendingMessage,
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        val currentThread = thread
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            currentThread == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Percakapan tidak ditemukan",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            else -> {
                val latestOfferId = currentThread.offers.lastOrNull()?.id
                val timeline = remember(currentThread) {
                    (currentThread.offers.map { ChatTimelineEntry.OfferEntry(it) } +
                        currentThread.messages.map { ChatTimelineEntry.MessageEntry(it) } +
                        currentThread.itemReferences.map { ChatTimelineEntry.ItemReferenceEntry(it) })
                        .sortedBy { it.sortKey }
                }
                val listState = rememberLazyListState()
                LaunchedEffect(timeline.size) {
                    if (timeline.isNotEmpty()) listState.animateScrollToItem(timeline.size - 1)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(
                        timeline,
                        key = { entry ->
                            when (entry) {
                                is ChatTimelineEntry.OfferEntry -> "offer-${entry.offer.id}"
                                is ChatTimelineEntry.MessageEntry -> "message-${entry.message.id}"
                                is ChatTimelineEntry.ItemReferenceEntry -> "item-ref-${entry.reference.id}"
                            }
                        }
                    ) { entry ->
                        when (entry) {
                            is ChatTimelineEntry.OfferEntry -> {
                                if (entry.offer.id == latestOfferId) {
                                    ChatOfferCard(
                                        offer = entry.offer,
                                        itemName = entry.offer.itemTitle,
                                        itemPhotoUrl = entry.offer.itemPhotoUrl,
                                        isSeller = currentThread.isSelling,
                                        isProcessing = isProcessingOffer,
                                        onAccept = { acceptTarget = entry.offer },
                                        onDeny = { denyTarget = entry.offer },
                                        onCancel = { cancelOffer(entry.offer) },
                                        onEdit = {
                                            offerEditError = null
                                            editOfferTarget = entry.offer
                                        },
                                        onItemClick = { onItemClick(entry.offer.itemId) },
                                        hasReview = entry.offer.id == reviewedOfferId,
                                        onGiveReview = { reviewTarget = entry.offer },
                                    )
                                } else {
                                    OfferStatusMessage(entry.offer, onClick = { onItemClick(entry.offer.itemId) })
                                }
                            }
                            is ChatTimelineEntry.MessageEntry ->
                                ChatMessageBubble(entry.message, isMine = entry.message.senderId == currentUserId)
                            is ChatTimelineEntry.ItemReferenceEntry ->
                                ChatItemReferenceCard(
                                    reference = entry.reference,
                                    onClick = { onItemClick(entry.reference.itemId) },
                                )
                        }
                    }
                    val error = actionError
                    if (error != null) {
                        item {
                            Text(
                                text = error,
                                color = RedTertiary,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerChatTopBar(
    counterpartName: String,
    onNavigateBack: () -> Unit,
    onNameClick: (() -> Unit)?,
) {
    CenterAlignedTopAppBar(
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Kembali")
            }
        },
        title = {
            Text(
                text = counterpartName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = if (onNameClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onNameClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                } else {
                    Modifier
                }
            )
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
    )
}

@Composable
private fun ChatItemReferenceCard(reference: ItemReference, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Membahas produk ini",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                ItemPhotoImage(
                    photoUrl = reference.itemPhotoUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reference.itemTitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = reference.itemPrice,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = BluePrimary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.ArrowForward,
                    contentDescription = "Lihat detail barang",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatOfferCard(
    offer: Offer,
    itemName: String,
    itemPhotoUrl: String?,
    isSeller: Boolean,
    isProcessing: Boolean,
    onAccept: () -> Unit,
    onDeny: () -> Unit,
    onCancel: () -> Unit = {},
    onEdit: () -> Unit = {},
    onItemClick: () -> Unit = {},
    hasReview: Boolean = false,
    onGiveReview: () -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable(onClick = onItemClick)
            ) {
                ItemPhotoImage(
                    photoUrl = itemPhotoUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = itemName,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isSeller) "Pembeli membuat penawaran" else "Kamu buat penawaran",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = formatRupiah(offer.amount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = BluePrimary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            when {
                offer.status == OfferStatus.PENDING && isSeller -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDeny,
                            enabled = !isProcessing,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Tolak")
                        }
                        Button(
                            onClick = onAccept,
                            enabled = !isProcessing,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Terima")
                        }
                    }
                }
                offer.status == OfferStatus.PENDING -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !isProcessing,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Batalkan")
                        }
                        Button(
                            onClick = onEdit,
                            enabled = !isProcessing,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Ubah Tawaran")
                        }
                    }
                }
                offer.status == OfferStatus.ACCEPTED -> {
                    Column {
                        Button(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (isSeller) "Kamu menerima tawaran ini" else "Tawaranmu telah diterima")
                        }
                        if (!isSeller && !offer.itemLocation.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = buildAnnotatedString {
                                    append("Silakan datang ke ${offer.itemLocation} dan lakukan pembayaran secara ")
                                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append("cash on delivery") }
                                    append(".")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                        if (!isSeller) {
                            Spacer(Modifier.height(8.dp))
                            if (hasReview) {
                                Text(
                                    text = "Ulasan terkirim, terima kasih!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BluePrimary
                                )
                            } else {
                                OutlinedButton(
                                    onClick = onGiveReview,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Beri Ulasan")
                                }
                            }
                        }
                    }
                }
                offer.status == OfferStatus.DENIED -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (isSeller) "Kamu menolak tawaran ini" else "Tawaran ditolak")
                    }
                }
                else -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Tawaran dibatalkan")
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferStatusMessage(offer: Offer, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .widthIn(max = 260.dp)
                .clickable(onClick = onClick)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    text = "Tawaran ${offer.status.toDisplayLabel().lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    text = formatRupiah(offer.amount),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = BluePrimary
                )
            }
        }
    }
}

private sealed class ChatTimelineEntry {
    abstract val sortKey: String

    data class OfferEntry(val offer: Offer) : ChatTimelineEntry() {
        override val sortKey get() = offer.createdAt ?: ""
    }

    data class MessageEntry(val message: Message) : ChatTimelineEntry() {
        override val sortKey get() = message.createdAt ?: ""
    }

    data class ItemReferenceEntry(val reference: ItemReference) : ChatTimelineEntry() {
        override val sortKey get() = reference.createdAt ?: ""
    }
}

@Composable
private fun ChatMessageBubble(message: Message, isMine: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isMine) BluePrimary else MaterialTheme.colorScheme.surface,
            modifier = Modifier.widthIn(max = 260.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun EmojiPickerPanel(onEmojiSelected: (String) -> Unit) {
    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
        factory = { context ->
            EmojiPickerView(context).apply {
                setOnEmojiPickedListener { emoji -> onEmojiSelected(emoji.emoji) }
            }
        }
    )
}

@Composable
private fun ChatInputBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    showEmojiPicker: Boolean,
    onEmojiClick: () -> Unit,
    onEmojiSelected: (String) -> Unit,
    onFieldFocused: () -> Unit,
    focusRequester: FocusRequester,
    isSending: Boolean,
) {
    val canSend = text.isNotBlank() && !isSending
    Surface(shadowElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onEmojiClick) {
                    Icon(
                        imageVector = if (showEmojiPicker) Icons.Filled.Keyboard else Icons.Filled.EmojiEmotions,
                        contentDescription = if (showEmojiPicker) "Tampilkan keyboard" else "Tampilkan emoji",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            text = "Ketik pesanmu...",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.isFocused) onFieldFocused() }
                )
                IconButton(onClick = onSend, enabled = canSend) {
                    Icon(
                        imageVector = Icons.Filled.Send,
                        contentDescription = "Kirim pesan",
                        tint = if (canSend) BluePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (showEmojiPicker) {
                EmojiPickerPanel(onEmojiSelected = onEmojiSelected)
            }
        }
    }
}

@Composable
private fun TerimaTawaranDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = Shapes.large, color = MaterialTheme.colorScheme.surface) {
            Box {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Terima tawaran ini?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Iklan ini akan ditandai terjual dan tawaran lain yang menunggu akan otomatis dibatalkan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onConfirm,
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Ya, Terima Tawaran", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, BluePrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Batalkan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TolakTawaranDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = Shapes.large, color = MaterialTheme.colorScheme.surface) {
            Box {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Tolak tawaran ini?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Pembeli akan diberi tahu bahwa tawarannya ditolak. Kamu masih bisa menerima tawaran lain untuk iklan ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Ya, Tolak", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, BluePrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BluePrimary),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "Batalkan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BeriUlasanDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, comment: String) -> Unit,
) {
    var rating by remember { mutableStateOf(0) }
    var comment by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = Shapes.large, color = MaterialTheme.colorScheme.surface) {
            Box {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = "Beri Ulasan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row {
                        repeat(5) { index ->
                            val starValue = index + 1
                            Icon(
                                imageVector = if (starValue <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = "Beri $starValue bintang",
                                tint = Color(0xFFFFC107),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { rating = starValue }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        placeholder = { Text("Bagaimana pengalamanmu? (opsional)") },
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
                        onClick = { onSubmit(rating, comment) },
                        enabled = !isSubmitting && rating > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = BluePrimary),
                        shape = Shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isSubmitting) "Mengirim..." else "Kirim Ulasan",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun SellerChatScreen2() {
    BarkoskuTheme {
        SellerChatScreen(conversationId = "", onNavigateBack = {})
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun TerimaTawaranDialogPreview() {
    BarkoskuTheme {
        TerimaTawaranDialog(onDismiss = {}, onConfirm = {})
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun TolakTawaranDialogPreview() {
    BarkoskuTheme {
        TolakTawaranDialog(onDismiss = {}, onConfirm = {})
    }
}
