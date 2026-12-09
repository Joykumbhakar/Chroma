package com.chroma.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.ui.components.IosAlertDialog
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SubmittedReportSummary(
    val id: String,
    val targetType: String,
    val reason: String,
    val status: String,
    val timestamp: Long
)

private data class ModerationNoticeItem(
    val id: String,
    val title: String,
    val reason: String,
    val targetId: String,
    val targetType: String,
    val timestamp: Long,
    val appealed: Boolean
)

@Composable
fun ReportsHistoryAndAppealsScreen(
    onBack: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val scope = rememberCoroutineScope()
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val db = remember { FirebaseFirestore.getInstance() }

    var reports by remember { mutableStateOf<List<SubmittedReportSummary>>(emptyList()) }
    var notices by remember { mutableStateOf<List<ModerationNoticeItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var appealTarget by remember { mutableStateOf<ModerationNoticeItem?>(null) }
    var appealText by remember { mutableStateOf("") }
    var isSubmittingAppeal by remember { mutableStateOf(false) }

    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    LaunchedEffect(uid) {
        if (uid.isNullOrBlank()) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        withContext(Dispatchers.IO) {
            val loadedReports = runCatching {
                db.collection("reports")
                    .whereEqualTo("reporterId", uid)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(40)
                    .get()
                    .await()
                    .documents
                    .map { doc ->
                        SubmittedReportSummary(
                            id = doc.id,
                            targetType = doc.getString("targetType") ?: doc.getString("type") ?: "content",
                            reason = doc.getString("reason") ?: "Flagged for review",
                            status = doc.getString("status") ?: "pending",
                            timestamp = doc.getLong("timestamp") ?: 0L
                        )
                    }
            }.getOrDefault(emptyList())

            val loadedNotices = runCatching {
                db.collection("users").document(uid)
                    .collection("moderation_notices")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(20)
                    .get()
                    .await()
                    .documents
                    .map { doc ->
                        ModerationNoticeItem(
                            id = doc.id,
                            title = doc.getString("title") ?: "Moderation Action",
                            reason = doc.getString("reason") ?: "Policy violation review",
                            targetId = doc.getString("targetId") ?: "",
                            targetType = doc.getString("targetType") ?: "content",
                            timestamp = doc.getLong("timestamp") ?: 0L,
                            appealed = doc.getBoolean("appealed") == true
                        )
                    }
            }.getOrDefault(emptyList())

            reports = loadedReports
            notices = loadedNotices
        }
        isLoading = false
    }

    OneUiCollapsingHeaderLayout(
        title = "Safety & Reports",
        subtitle = "Submitted reports, notices & appeals",
        onBack = onBack
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (isLoading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                }
            } else {
                item {
                    Text(
                        text = "Moderation Notices (${notices.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted
                    )
                }

                if (notices.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.glassBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Lucide.ShieldCheck, null, tint = Color(0xFF10B981), modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Your account has no active moderation strikes.",
                                    fontSize = 13.5.sp,
                                    color = colors.textMain
                                )
                            }
                        }
                    }
                } else {
                    items(notices, key = { it.id }) { notice ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.glassBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(notice.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                    if (notice.timestamp > 0L) {
                                        Text(dateFmt.format(Date(notice.timestamp)), fontSize = 11.5.sp, color = colors.textMuted)
                                    }
                                }
                                Text(notice.reason, fontSize = 13.sp, color = colors.textMuted)
                                if (!notice.appealed) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF0381FE).copy(alpha = 0.14f),
                                        modifier = Modifier.clickable {
                                            appealText = ""
                                            appealTarget = notice
                                        }
                                    ) {
                                        Text(
                                            text = "Appeal Decision",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF0381FE),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                } else {
                                    Text("Appeal submitted for review", fontSize = 12.sp, color = Color(0xFF10B981))
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Reports You Submitted (${reports.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (reports.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.glassBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Lucide.Flag, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                                Text("You haven't submitted any reports yet.", fontSize = 13.5.sp, color = colors.textMuted)
                            }
                        }
                    }
                } else {
                    items(reports, key = { it.id }) { report ->
                        val statusColor = when (report.status.lowercase()) {
                            "resolved", "action_taken" -> Color(0xFF10B981)
                            "dismissed" -> Color(0xFF8E8E93)
                            else -> Color(0xFFF59E0B)
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.glassBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "${report.targetType.replace('_', ' ').uppercase()} REPORT",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textMuted
                                    )
                                    Text(
                                        text = report.reason,
                                        fontSize = 13.5.sp,
                                        color = colors.textMain,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (report.timestamp > 0L) {
                                        Text(dateFmt.format(Date(report.timestamp)), fontSize = 11.sp, color = colors.textMuted)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(statusColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = report.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    appealTarget?.let { target ->
        IosAlertDialog(
            title = "Appeal Decision",
            message = "Explain why this ${target.targetType} should be reinstated.",
            confirmText = if (isSubmittingAppeal) "Submitting..." else "Submit Appeal",
            confirmEnabled = !isSubmittingAppeal && appealText.trim().length >= 5,
            onConfirm = {
                val callerUid = uid ?: return@IosAlertDialog
                val cleanReason = appealText.trim()
                isSubmittingAppeal = true
                scope.launch(Dispatchers.IO) {
                    try {
                        db.collection("moderation_appeals").add(
                            mapOf(
                                "appellantId" to callerUid,
                                "targetId" to target.targetId.ifBlank { target.id },
                                "targetType" to target.targetType,
                                "reason" to cleanReason,
                                "status" to "pending",
                                "timestamp" to System.currentTimeMillis()
                            )
                        ).await()
                        withContext(Dispatchers.Main) {
                            notices = notices.map { if (it.id == target.id) it.copy(appealed = true) else it }
                            appealTarget = null
                            isSubmittingAppeal = false
                            ToastManager.showToast("Appeal submitted")
                        }
                    } catch (_: Exception) {
                        withContext(Dispatchers.Main) {
                            isSubmittingAppeal = false
                            ToastManager.showToast("Failed to submit appeal")
                        }
                    }
                }
            },
            dismissText = "Cancel",
            onDismiss = { if (!isSubmittingAppeal) appealTarget = null },
            customContent = {
                OutlinedTextField(
                    value = appealText,
                    onValueChange = { appealText = it.take(1500) },
                    placeholder = { Text("Provide context (min 5 characters)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    minLines = 3
                )
            }
        )
    }
}
