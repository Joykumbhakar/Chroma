package com.chroma.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.data.SavedAccount
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSwitcherSheet(
    activeUid: String?,
    onDismiss: () -> Unit,
    onSwitchAccount: (SavedAccount) -> Unit,
    onAddAccount: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    var savedAccounts by remember { mutableStateOf(SavedAccountManager.getSavedAccounts(context)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (colors.isDark) Color(0xFF141418) else Color(0xFFF7F8FA),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Switch Account",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMain
            )

            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(savedAccounts, key = { it.uid }) { acct ->
                    val isCurrent = acct.uid == activeUid
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isCurrent) Color(0xFF0A84FF).copy(alpha = 0.12f) else colors.glassBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                if (!isCurrent) onSwitchAccount(acct)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (acct.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = acct.avatarUrl,
                                    contentDescription = acct.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(42.dp).clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0A84FF).copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = acct.displayName.take(1).uppercase(),
                                        color = Color(0xFF0A84FF),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = acct.displayName.ifBlank { "Creator" },
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (acct.username.isNotBlank()) "@${acct.username}" else acct.email,
                                    fontSize = 12.sp,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Icon(Lucide.CircleCheck, null, tint = Color(0xFF0A84FF), modifier = Modifier.size(20.dp))
                            } else {
                                IconButton(
                                    onClick = {
                                        SavedAccountManager.removeAccount(context, acct.uid)
                                        savedAccounts = SavedAccountManager.getSavedAccounts(context)
                                    }
                                ) {
                                    Icon(Lucide.X, "Remove", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0A84FF).copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onDismiss()
                        onAddAccount()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Lucide.UserPlus, null, tint = Color(0xFF0A84FF), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Add or Switch Account",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0A84FF)
                    )
                }
            }
        }
    }
}
