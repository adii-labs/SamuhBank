package com.samuhbank.app.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuhbank.app.data.GroupSettings
import com.samuhbank.app.data.Member
import com.samuhbank.app.data.MemberSummary
import com.samuhbank.app.data.MonthUtil
import com.samuhbank.app.data.Payment

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberDetailScreen(
    settings: GroupSettings,
    summary: MemberSummary,
    payments: List<Payment>,
    onBack: () -> Unit,
    onAddPayment: () -> Unit,
    onEditMember: (Member) -> Unit,
    onDeleteMember: (Long) -> Unit,
    onDeletePayment: (Long) -> Unit
) {
    val context = LocalContext.current
    var paymentToDelete by remember { mutableStateOf<Payment?>(null) }
    var showDeleteMemberConfirm by remember { mutableStateOf(false) }

    val currentYm = remember { MonthUtil.currentYm() }
    val endYm = maxOf(currentYm, summary.paidMonths.maxOrNull() ?: currentYm)
    val allTimelineMonths = remember(summary.member.joinYm, endYm) {
        MonthUtil.monthsBetweenInclusive(summary.member.joinYm, endYm)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SamuhColors.BgDark),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = SamuhColors.TextPrimary
                    )
                }
                Text(
                    text = "Member Khata",
                    color = SamuhColors.TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    val text = buildStatementText(settings, summary, payments)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, text)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Hisaab Share Karein"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = SamuhColors.Sky)
                }
                IconButton(onClick = { onEditMember(summary.member) }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = SamuhColors.TextSecondary)
                }
                IconButton(onClick = { showDeleteMemberConfirm = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = SamuhColors.Red.copy(alpha = 0.85f))
                }
            }
        }

        // Member Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.BorderDark)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MemberAvatar(
                        name = summary.member.name,
                        photoBase64 = summary.member.photoBase64,
                        size = 62.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary.member.name,
                            color = SamuhColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (summary.member.phone.isNotBlank()) {
                            Text(
                                text = summary.member.phone,
                                color = SamuhColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            text = "Shuruat: ${MonthUtil.formatYm(summary.member.joinYm)}",
                            color = SamuhColors.Sky,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 3 KPI Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMiniCard(
                    title = "Total Jama",
                    value = MonthUtil.formatRupees(summary.totalPaidAmount),
                    valueColor = SamuhColors.Emerald,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = "Paid Mahine",
                    value = "${summary.paidMonths.size}",
                    valueColor = SamuhColors.Sky,
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    title = "Aaj Tak Baki",
                    value = MonthUtil.formatRupees(summary.pendingAmount),
                    valueColor = if (summary.pendingAmount > 0) SamuhColors.Amber else SamuhColors.Emerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Pending Months Alert Card
        if (summary.pendingMonths.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.AmberBg.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, SamuhColors.Amber.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Baki Mahine (${summary.pendingMonths.size} mahine • ${MonthUtil.formatRupees(summary.pendingAmount)})",
                            color = SamuhColors.Amber,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = summary.pendingMonths.joinToString(", ") { MonthUtil.formatYm(it) },
                            color = SamuhColors.TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // Record Payment Button
        item {
            Button(
                onClick = onAddPayment,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SamuhColors.Emerald,
                    contentColor = SamuhColors.BgDark
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Paisa Jama Karein (Agla: ${MonthUtil.formatYm(summary.nextUnpaidYm)})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Month-by-Month Status Grid
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                border = BorderStroke(1.dp, SamuhColors.BorderDark)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Har Mahine Ka Status",
                        color = SamuhColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (ym in allTimelineMonths) {
                            val isPaid = ym in summary.paidMonthDates
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPaid) SamuhColors.EmeraldBg else SamuhColors.RedBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPaid) SamuhColors.Emerald.copy(alpha = 0.5f) else SamuhColors.Red.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = "${MonthUtil.formatYm(ym)} ${if (isPaid) "✓" else "•"}",
                                    color = if (isPaid) SamuhColors.Emerald else SamuhColors.Red,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Payment History Header
        item {
            Text(
                text = "Jama History (Kab-Kab Kitna Diya)",
                color = SamuhColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (payments.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(1.dp, SamuhColors.BorderDark)
                ) {
                    Text(
                        text = "Abhi tak koi jama entry nahi hai.",
                        color = SamuhColors.TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(payments, key = { it.id }) { payment ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
                    border = BorderStroke(1.dp, SamuhColors.BorderDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = MonthUtil.formatRupees(payment.amount),
                                    color = SamuhColors.Emerald,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "(${payment.monthsCount} mahine)",
                                    color = SamuhColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Jama Tarikh: ${MonthUtil.formatDisplayDate(payment.paidDate)}",
                                color = SamuhColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Mahine: ${payment.coveredMonths.joinToString(", ") { MonthUtil.formatYm(it) }}",
                                color = SamuhColors.Sky,
                                fontSize = 12.sp
                            )
                            if (payment.note.isNotBlank()) {
                                Text(
                                    text = "Note: ${payment.note}",
                                    color = SamuhColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        IconButton(onClick = { paymentToDelete = payment }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Payment",
                                tint = SamuhColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }

    // Confirm Delete Payment
    paymentToDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            containerColor = SamuhColors.CardDark,
            title = { Text("Entry Hatayein?", color = SamuhColors.TextPrimary) },
            text = {
                Text(
                    "${MonthUtil.formatRupees(p.amount)} (${p.coveredMonths.joinToString(", ") { MonthUtil.formatYm(it) }}) ki entry delete karni hai?",
                    color = SamuhColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePayment(p.id)
                    paymentToDelete = null
                }) {
                    Text("Haan, Delete Karein", color = SamuhColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) {
                    Text("Cancel", color = SamuhColors.TextSecondary)
                }
            }
        )
    }

    // Confirm Delete Member
    if (showDeleteMemberConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteMemberConfirm = false },
            containerColor = SamuhColors.CardDark,
            title = { Text("Member Delete Karein?", color = SamuhColors.TextPrimary) },
            text = {
                Text(
                    "${summary.member.name} aur unki saari payment entries hamesha ke liye delete ho jayengi.",
                    color = SamuhColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteMemberConfirm = false
                    onDeleteMember(summary.member.id)
                }) {
                    Text("Delete", color = SamuhColors.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteMemberConfirm = false }) {
                    Text("Cancel", color = SamuhColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SamuhColors.CardDark),
        border = BorderStroke(1.dp, SamuhColors.BorderDark)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, color = SamuhColors.TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(text = value, color = valueColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun buildStatementText(
    settings: GroupSettings,
    summary: MemberSummary,
    payments: List<Payment>
): String {
    val sb = StringBuilder()
    sb.appendLine("*${settings.groupName} — Khata Statement*")
    sb.appendLine("Member: ${summary.member.name}")
    sb.appendLine("Shuruat: ${MonthUtil.formatYm(summary.member.joinYm)}")
    sb.appendLine("Total Jama: ${MonthUtil.formatRupees(summary.totalPaidAmount)} (${summary.paidMonths.size} mahine)")
    if (summary.pendingMonths.isNotEmpty()) {
        sb.appendLine("Aaj Tak Baki: ${MonthUtil.formatRupees(summary.pendingAmount)} (${summary.pendingMonths.size} mahine)")
        sb.appendLine("Baki Mahine: ${summary.pendingMonths.joinToString(", ") { MonthUtil.formatYm(it) }}")
    } else {
        sb.appendLine("Aaj Tak Baki: ₹0 (Clear)")
    }
    if (payments.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("Jama History:")
        for (p in payments) {
            val months = p.coveredMonths.joinToString(", ") { MonthUtil.formatYm(it) }
            sb.appendLine("• ${MonthUtil.formatDisplayDate(p.paidDate)} — ${MonthUtil.formatRupees(p.amount)} ($months)")
        }
    }
    return sb.toString().trim()
}
