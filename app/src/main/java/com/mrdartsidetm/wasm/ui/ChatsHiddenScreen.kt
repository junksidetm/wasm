package com.mrdartsidetm.wasm.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrdartsidetm.wasm.R
import com.mrdartsidetm.wasm.ui.instagram.InstagramViewModel
import com.mrdartsidetm.wasm.ui.instagram.getAvatarColor
import com.mrdartsidetm.wasm.ui.theme.GoogleSansFlexOnboarding875

private data class HiddenChatEntryUi(
    val key: String,
    val platform: String,
    val conversationId: String,
    val title: String,
    val subtitle: String,
    val timestamp: String,
    val avatarPath: String?,
    val fallbackColor: Color
)

/**
 * Full-page "Chats Hidden" vault listing all locked & hidden WhatsApp and Instagram chats.
 * Accessed via 5 taps on Settings -> About -> Version pill + 6-digit Chat Lock PIN verification.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsHiddenScreen(
    whatsappViewModel: ChatViewModel,
    instagramViewModel: InstagramViewModel,
    onOpenWhatsAppChat: (String) -> Unit,
    onOpenInstagramChat: (String) -> Unit,
    onConfirmation: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val waConversations by whatsappViewModel.conversations.collectAsStateWithLifecycle()
    val igConversations by instagramViewModel.conversations.collectAsStateWithLifecycle()

    val hiddenChats = remember(waConversations, igConversations) {
        val waHidden = waConversations
            .filter { it.isLocked || it.isHidden }
            .map { conv ->
                HiddenChatEntryUi(
                    key = "wa_${conv.id}",
                    platform = "whatsapp",
                    conversationId = conv.id,
                    title = conv.title,
                    subtitle = conv.lastMessage.ifBlank { "${conv.messageCount} messages" },
                    timestamp = conv.lastTimestamp,
                    avatarPath = conv.avatarPath,
                    fallbackColor = getWhatsAppAvatarColor(conv.title)
                )
            }
        val igHidden = igConversations
            .filter { it.isLocked || it.isHidden }
            .map { conv ->
                HiddenChatEntryUi(
                    key = "ig_${conv.id}",
                    platform = "instagram",
                    conversationId = conv.id,
                    title = conv.title,
                    subtitle = conv.lastMessage.ifBlank { "${conv.messageCount} messages" },
                    timestamp = conv.lastTimestamp,
                    avatarPath = conv.avatarPath,
                    fallbackColor = getAvatarColor(conv.title)
                )
            }
        waHidden + igHidden
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Chats Hidden",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = GoogleSansFlexOnboarding875,
                            fontWeight = FontWeight(875)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (hiddenChats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Text(
                        text = "No Locked Chats",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Open any chat and turn on the Chat Lock switch in its 3-dot menu to hide it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(hiddenChats, key = { it.key }) { item ->
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                if (item.platform == "whatsapp") {
                                    onOpenWhatsAppChat(item.conversationId)
                                } else {
                                    onOpenInstagramChat(item.conversationId)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                ConversationAvatar(
                                    title = item.title,
                                    avatarPath = item.avatarPath,
                                    fallbackColor = item.fallbackColor,
                                    modifier = Modifier.size(48.dp)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.BottomEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(
                                                id = if (item.platform == "whatsapp") {
                                                    R.drawable.ic_nav_whatsapp
                                                } else {
                                                    R.drawable.ic_nav_instagram
                                                }
                                            ),
                                            contentDescription = null,
                                            tint = if (item.platform == "whatsapp") {
                                                Color(0xFF25D366)
                                            } else {
                                                Color(0xFFE1306C)
                                            },
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.timestamp.isNotBlank()) {
                                    Text(
                                        text = item.timestamp,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            TextButton(
                                onClick = {
                                    if (item.platform == "whatsapp") {
                                        whatsappViewModel.setConversationLocked(item.conversationId, false)
                                    } else {
                                        instagramViewModel.setConversationLocked(item.conversationId, false)
                                    }
                                    onConfirmation("\"${item.title}\" unlocked and moved back to Home")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Unlock")
                            }
                        }
                    }
                }
            }
        }
    }
}
